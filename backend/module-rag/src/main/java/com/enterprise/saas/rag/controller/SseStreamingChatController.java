package com.enterprise.saas.rag.controller;

import com.enterprise.saas.rag.dto.ChatQueryRequest;
import com.enterprise.saas.rag.dto.ChatQueryResponse;
import com.enterprise.saas.rag.model.ChatMessage;
import com.enterprise.saas.rag.model.ChatSession;
import com.enterprise.saas.rag.repository.ChatMessageRepository;
import com.enterprise.saas.rag.repository.ChatSessionRepository;
import com.enterprise.saas.rag.service.RagService;
import com.enterprise.saas.security.principal.UserPrincipal;
import com.enterprise.saas.tenant.context.TenantContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class SseStreamingChatController {

    private final RagService ragService;
    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;

    private final ScheduledExecutorService heartbeatScheduler = Executors.newSingleThreadScheduledExecutor();

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(
            @Valid @RequestBody ChatQueryRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        UUID userId = principal != null ? principal.getId() : UUID.randomUUID();

        // 3-minute timeout for streaming response
        SseEmitter emitter = new SseEmitter(180_000L);

        // Schedule periodic heartbeat comment to keep HTTP connection alive through firewalls
        var heartbeat = heartbeatScheduler.scheduleAtFixedRate(() -> {
            try {
                emitter.send(SseEmitter.event().comment("ping"));
            } catch (IOException e) {
                // Client disconnected
            }
        }, 15, 15, TimeUnit.SECONDS);

        emitter.onCompletion(() -> heartbeat.cancel(true));
        emitter.onTimeout(() -> heartbeat.cancel(true));
        emitter.onError(t -> heartbeat.cancel(true));

        ragService.streamChat(request, userId, emitter);
        return emitter;
    }

    @PostMapping("/query")
    public ResponseEntity<ChatQueryResponse> queryChat(
            @Valid @RequestBody ChatQueryRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        UUID userId = principal != null ? principal.getId() : UUID.randomUUID();
        return ResponseEntity.ok(ragService.executeChat(request, userId));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ChatSession>> listSessions(@AuthenticationPrincipal UserPrincipal principal) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        UUID userId = principal.getId();
        return ResponseEntity.ok(sessionRepository.findAllByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, userId));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<List<ChatMessage>> getSessionMessages(
            @PathVariable UUID sessionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        return ResponseEntity.ok(messageRepository.findAllBySessionIdAndTenantIdOrderByCreatedAtAsc(sessionId, tenantId));
    }
}
