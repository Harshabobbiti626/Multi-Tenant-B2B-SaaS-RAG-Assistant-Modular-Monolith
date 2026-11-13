package com.enterprise.saas.document.dto;

import com.enterprise.saas.document.model.Document;
import com.enterprise.saas.document.model.DocumentStatus;

import java.time.Instant;
import java.util.UUID;

public record DocumentDto(
    UUID id,
    UUID tenantId,
    String title,
    String fileKey,
    String mimeType,
    Long fileSize,
    DocumentStatus status,
    String errorMessage,
    Integer chunkCount,
    Instant createdAt
) {
    public static DocumentDto fromEntity(Document doc) {
        return new DocumentDto(
            doc.getId(),
            doc.getTenantId(),
            doc.getTitle(),
            doc.getFileKey(),
            doc.getMimeType(),
            doc.getFileSize(),
            doc.getStatus(),
            doc.getErrorMessage(),
            doc.getChunkCount(),
            doc.getCreatedAt()
        );
    }
}

