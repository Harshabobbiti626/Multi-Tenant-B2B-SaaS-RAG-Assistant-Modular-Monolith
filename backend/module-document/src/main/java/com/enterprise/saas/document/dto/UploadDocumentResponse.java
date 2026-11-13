package com.enterprise.saas.document.dto;

import com.enterprise.saas.document.model.DocumentStatus;
import java.util.UUID;

public record UploadDocumentResponse(
    UUID documentId,
    String title,
    Long fileSize,
    DocumentStatus status,
    String message
) {}

