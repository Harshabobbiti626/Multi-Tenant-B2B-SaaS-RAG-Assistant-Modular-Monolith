package com.enterprise.saas.document.queue;

import java.io.Serializable;
import java.util.UUID;

public record DocumentIngestMessage(
    UUID documentId,
    UUID tenantId,
    String fileKey,
    String mimeType,
    String title,
    int retryCount
) implements Serializable {}

