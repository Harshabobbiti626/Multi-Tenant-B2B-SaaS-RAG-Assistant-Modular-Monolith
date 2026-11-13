package com.enterprise.saas.rag.repository;

import com.enterprise.saas.rag.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findAllBySessionIdAndTenantIdOrderByCreatedAtAsc(UUID sessionId, UUID tenantId);

    void deleteAllBySessionIdAndTenantId(UUID sessionId, UUID tenantId);
}

