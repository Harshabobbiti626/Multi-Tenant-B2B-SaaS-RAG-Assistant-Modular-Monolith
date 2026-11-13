package com.enterprise.saas.rag.service;

import com.enterprise.saas.rag.dto.ChatQueryRequest;
import com.enterprise.saas.rag.dto.ChatQueryResponse;
import com.enterprise.saas.rag.model.ChatMessage;
import com.enterprise.saas.rag.model.ChatSession;
import com.enterprise.saas.rag.model.MessageSender;
import com.enterprise.saas.rag.ratelimit.TenantRateLimiter;
import com.enterprise.saas.rag.repository.ChatMessageRepository;
import com.enterprise.saas.rag.repository.ChatSessionRepository;
import com.enterprise.saas.rag.retrieval.HybridSearchRepository;
import com.enterprise.saas.rag.retrieval.HybridSearchResult;
import com.enterprise.saas.tenant.context.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RagServiceImpl implements RagService {

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final HybridSearchRepository searchRepository;
    private final TenantRateLimiter rateLimiter;
    private final Executor ragStreamExecutor;

    public RagServiceImpl(
            ChatSessionRepository sessionRepository,
            ChatMessageRepository messageRepository,
            HybridSearchRepository searchRepository,
            TenantRateLimiter rateLimiter,
            @Qualifier("ragStreamExecutor") Executor ragStreamExecutor) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.searchRepository = searchRepository;
        this.rateLimiter = rateLimiter;
        this.ragStreamExecutor = ragStreamExecutor;
    }

    @Autowired(required = false)
    private ChatClient.Builder chatClientBuilder;

    private static final String SYSTEM_PROMPT_TEMPLATE = """
        You are the Enterprise AI Assistant for this corporate multi-tenant workspace.
        Your mission is to answer questions strictly using the corporate knowledge base context provided below.
        
        Rules:
        1. Only rely on the facts directly mentioned in the Context.
        2. If the context does not contain the answer, reply clearly: "I could not find relevant documentation in your enterprise knowledge base to answer this question."
        3. Never hallucinate facts or leak information outside this tenant's scope.
        4. Refer to document titles when citing answers.

        --- CONTEXT ---
        %s
        ---------------
        """;

    @Override
    @Transactional
    public ChatQueryResponse executeChat(ChatQueryRequest request, UUID userId) {
        UUID tenantId = TenantContext.getRequiredTenantId();

        if (!rateLimiter.allowQuery(tenantId)) {
            throw new IllegalStateException("Query rate limit exceeded for your tenant. Please try again shortly.");
        }

        ChatSession session = getOrCreateSession(request.sessionId(), tenantId, userId, request.query());

        // 1. Save user message
        messageRepository.save(ChatMessage.builder()
                .sessionId(session.getId())
                .tenantId(tenantId)
                .sender(MessageSender.USER)
                .content(request.query())
                .build());

        // 2. Retrieve relevant context chunks
        List<HybridSearchResult> chunks = searchRepository.searchRelevantChunks(tenantId, request.query(), 5);

        // 3. Generate response
        String answer;
        if (chunks.isEmpty()) {
            answer = "I could not find relevant documentation in your enterprise knowledge base to answer this question.";
        } else {
            answer = generateLlmAnswer(chunks, request.query());
        }

        // 4. Save assistant response
        String citedIds = chunks.stream().map(c -> c.chunkId().toString()).collect(Collectors.joining(","));
        messageRepository.save(ChatMessage.builder()
                .sessionId(session.getId())
                .tenantId(tenantId)
                .sender(MessageSender.ASSISTANT)
                .content(answer)
                .citedChunkIds(citedIds)
                .build());

        List<ChatQueryResponse.CitationDto> citations = chunks.stream()
                .map(c -> new ChatQueryResponse.CitationDto(
                        c.chunkId(),
                        c.documentId(),
                        c.documentTitle(),
                        c.chunkIndex(),
                        c.content().substring(0, Math.min(180, c.content().length())) + "..."
                ))
                .toList();

        return new ChatQueryResponse(session.getId(), answer, citations);
    }

    @Override
    public void streamChat(ChatQueryRequest request, UUID userId, SseEmitter emitter) {
        UUID tenantId = TenantContext.getRequiredTenantId();

        if (!rateLimiter.allowQuery(tenantId)) {
            try {
                emitter.send(SseEmitter.event().name("error").data("Tenant rate limit exceeded. Please wait a moment."));
                emitter.complete();
            } catch (IOException ignored) {}
            return;
        }

        ChatSession session = getOrCreateSession(request.sessionId(), tenantId, userId, request.query());

        // Save user message
        messageRepository.save(ChatMessage.builder()
                .sessionId(session.getId())
                .tenantId(tenantId)
                .sender(MessageSender.USER)
                .content(request.query())
                .build());

        // Retrieve chunks
        List<HybridSearchResult> chunks = searchRepository.searchRelevantChunks(tenantId, request.query(), 5);

        // Send initial metadata event with citations
        try {
            emitter.send(SseEmitter.event()
                    .name("meta")
                    .data("{\"sessionId\":\"" + session.getId() + "\",\"citationsCount\":" + chunks.size() + "}"));
        } catch (IOException e) {
            log.warn("Client disconnected before metadata could be sent: {}", e.getMessage());
            emitter.completeWithError(e);
            return;
        }

        // Stream tokens using bounded, tenant-aware async executor
        ragStreamExecutor.execute(() -> {
            try {
                TenantContext.setTenantId(tenantId);
                StringBuilder fullResponse = new StringBuilder();

                if (chunks.isEmpty()) {
                    String fallback = "I could not find relevant documentation in your enterprise knowledge base to answer this question.";
                    sendToken(emitter, fallback);
                    fullResponse.append(fallback);
                } else if (chatClientBuilder != null) {
                    try {
                        String context = chunks.stream()
                                .map(c -> String.format("[%s (Chunk %d)]: %s", c.documentTitle(), c.chunkIndex(), c.content()))
                                .collect(Collectors.joining("\n\n"));

                        ChatClient client = chatClientBuilder.build();
                        client.prompt()
                                .system(String.format(SYSTEM_PROMPT_TEMPLATE, context))
                                .user(request.query())
                                .stream()
                                .content()
                                .subscribe(
                                        token -> {
                                            sendToken(emitter, token);
                                            fullResponse.append(token);
                                        },
                                        error -> {
                                            log.error("Error streaming from Spring AI LLM", error);
                                            sendToken(emitter, "\n[Stream Interrupted: " + error.getMessage() + "]");
                                            emitter.completeWithError(error);
                                        },
                                        () -> {
                                            persistAssistantResponse(session.getId(), tenantId, fullResponse.toString(), chunks);
                                            emitter.complete();
                                        }
                                );
                        return;
                    } catch (Exception ex) {
                        log.warn("Spring AI invocation failed, using synthetic fallback stream: {}", ex.getMessage());
                    }
                }

                // Fallback simulation if no external LLM configured
                if (fullResponse.isEmpty()) {
                    String syntheticAnswer = buildSyntheticAnswer(chunks, request.query());
                    String[] words = syntheticAnswer.split(" ");
                    for (String word : words) {
                        sendToken(emitter, word + " ");
                        fullResponse.append(word).append(" ");
                        Thread.sleep(30);
                    }
                    persistAssistantResponse(session.getId(), tenantId, fullResponse.toString(), chunks);
                    emitter.complete();
                }

            } catch (Exception ex) {
                log.error("SSE streaming failure", ex);
                emitter.completeWithError(ex);
            } finally {
                TenantContext.clear();
            }
        });
    }

    private void sendToken(SseEmitter emitter, String token) {
        try {
            emitter.send(SseEmitter.event().name("token").data(token));
        } catch (IOException e) {
            log.debug("SSE client closed connection");
        }
    }

    private void persistAssistantResponse(UUID sessionId, UUID tenantId, String content, List<HybridSearchResult> chunks) {
        try {
            String citedIds = chunks.stream().map(c -> c.chunkId().toString()).collect(Collectors.joining(","));
            messageRepository.save(ChatMessage.builder()
                    .sessionId(sessionId)
                    .tenantId(tenantId)
                    .sender(MessageSender.ASSISTANT)
                    .content(content)
                    .citedChunkIds(citedIds)
                    .build());
        } catch (Exception e) {
            log.error("Failed to persist assistant response", e);
        }
    }

    private String buildSyntheticAnswer(List<HybridSearchResult> chunks, String query) {
        StringBuilder sb = new StringBuilder();
        sb.append("Based on the enterprise documents: ");
        for (HybridSearchResult c : chunks) {
            sb.append("\n• In **").append(c.documentTitle()).append("** (Chunk ").append(c.chunkIndex()).append("): ")
              .append(c.content().substring(0, Math.min(120, c.content().length()))).append("...");
        }
        return sb.toString();
    }

    private String generateLlmAnswer(List<HybridSearchResult> chunks, String query) {
        if (chatClientBuilder != null) {
            try {
                String context = chunks.stream()
                        .map(c -> String.format("[%s (Chunk %d)]: %s", c.documentTitle(), c.chunkIndex(), c.content()))
                        .collect(Collectors.joining("\n\n"));

                ChatClient client = chatClientBuilder.build();
                return client.prompt()
                        .system(String.format(SYSTEM_PROMPT_TEMPLATE, context))
                        .user(query)
                        .call()
                        .content();
            } catch (Exception e) {
                log.warn("Spring AI direct call failed, using fallback summary: {}", e.getMessage());
            }
        }
        return buildSyntheticAnswer(chunks, query);
    }

    private ChatSession getOrCreateSession(UUID sessionId, UUID tenantId, UUID userId, String initialQuery) {
        if (sessionId != null) {
            Optional<ChatSession> existing = sessionRepository.findByIdAndTenantId(sessionId, tenantId);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        String title = initialQuery.length() > 30 ? initialQuery.substring(0, 30) + "..." : initialQuery;
        return sessionRepository.save(ChatSession.builder()
                .tenantId(tenantId)
                .userId(userId)
                .title(title)
                .build());
    }
}

