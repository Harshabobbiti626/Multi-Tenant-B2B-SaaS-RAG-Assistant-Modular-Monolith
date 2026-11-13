package com.enterprise.saas.document;

import com.enterprise.saas.document.model.Document;
import com.enterprise.saas.document.model.DocumentStatus;
import com.enterprise.saas.document.queue.DocumentIngestMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentPipelineIntegrationTest {

    @Test
    @DisplayName("Should construct document and async ingestion queue message correctly")
    void shouldConstructDocumentAndMessage() {
        UUID tenantId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        Document doc = Document.builder()
                .id(documentId)
                .tenantId(tenantId)
                .title("Corporate Travel Policy.pdf")
                .fileKey("tenants/" + tenantId + "/policy.pdf")
                .mimeType("application/pdf")
                .fileSize(1024L * 500)
                .status(DocumentStatus.QUEUED)
                .build();

        assertThat(doc.getStatus()).isEqualTo(DocumentStatus.QUEUED);
        assertThat(doc.getTitle()).contains(".pdf");

        DocumentIngestMessage msg = new DocumentIngestMessage(
                doc.getId(),
                doc.getTenantId(),
                doc.getFileKey(),
                doc.getMimeType(),
                doc.getTitle(),
                0
        );

        assertThat(msg.documentId()).isEqualTo(documentId);
        assertThat(msg.tenantId()).isEqualTo(tenantId);
        assertThat(msg.retryCount()).isEqualTo(0);
    }
}
