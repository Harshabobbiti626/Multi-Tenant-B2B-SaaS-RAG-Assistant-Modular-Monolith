package com.enterprise.saas.rag;

import com.enterprise.saas.rag.dto.ChatQueryRequest;
import com.enterprise.saas.rag.dto.ChatQueryResponse;
import com.enterprise.saas.rag.model.ChatSession;
import com.enterprise.saas.rag.ratelimit.TenantRateLimiter;
import com.enterprise.saas.rag.repository.ChatMessageRepository;
import com.enterprise.saas.rag.repository.ChatSessionRepository;
import com.enterprise.saas.rag.retrieval.HybridSearchRepository;
import com.enterprise.saas.rag.retrieval.HybridSearchResult;
import com.enterprise.saas.rag.service.RagServiceImpl;
import com.enterprise.saas.tenant.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceUnitTest {

    @Mock
    private ChatSessionRepository sessionRepository;

    @Mock
    private ChatMessageRepository messageRepository;

    @Mock
    private HybridSearchRepository searchRepository;

    @Mock
    private TenantRateLimiter rateLimiter;

    @Mock
    private java.util.concurrent.Executor ragStreamExecutor;

    @InjectMocks
    private RagServiceImpl ragService;

    private UUID tenantId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        TenantContext.setTenantId(tenantId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Should retrieve citations and generate grounded RAG response")
    void shouldExecuteGroundedRAG() {
        UUID sessionId = UUID.randomUUID();
        when(rateLimiter.allowQuery(tenantId)).thenReturn(true);

        when(sessionRepository.save(any(ChatSession.class))).thenReturn(
                ChatSession.builder().id(sessionId).tenantId(tenantId).userId(userId).title("Policy Query").build());

        HybridSearchResult chunk = new HybridSearchResult(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Employee Handbook",
                1,
                "Meals during travel are reimbursed up to $75 daily.",
                0.92);
        when(searchRepository.searchRelevantChunks(eq(tenantId), any(), eq(5)))
                .thenReturn(List.of(chunk));

        ChatQueryResponse response = ragService.executeChat(
                new ChatQueryRequest(sessionId, "What is the travel meal limit?"),
                userId);

        assertThat(response).isNotNull();
        assertThat(response.citations()).hasSize(1);
        assertThat(response.citations().get(0).documentTitle()).isEqualTo("Employee Handbook");
        assertThat(response.answer()).contains("Employee Handbook");
    }
}
