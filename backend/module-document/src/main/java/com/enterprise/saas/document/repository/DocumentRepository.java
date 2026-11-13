package com.enterprise.saas.document.repository;

import com.enterprise.saas.document.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    Optional<Document> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndChecksumSha256(UUID tenantId, String checksumSha256);
}

