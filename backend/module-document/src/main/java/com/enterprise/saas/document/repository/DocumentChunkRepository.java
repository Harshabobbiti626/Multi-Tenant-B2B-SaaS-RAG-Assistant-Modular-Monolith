package com.enterprise.saas.document.repository;

import com.enterprise.saas.document.model.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {

    List<DocumentChunk> findAllByTenantIdAndDocumentIdOrderByChunkIndexAsc(UUID tenantId, UUID documentId);

    void deleteAllByTenantIdAndDocumentId(UUID tenantId, UUID documentId);
}

