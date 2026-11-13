package com.enterprise.saas.document.queue;

import com.enterprise.saas.document.model.Document;
import com.enterprise.saas.document.model.DocumentChunk;
import com.enterprise.saas.document.model.DocumentStatus;
import com.enterprise.saas.document.parser.DocumentChunker;
import com.enterprise.saas.document.parser.DocumentParser;
import com.enterprise.saas.document.repository.DocumentChunkRepository;
import com.enterprise.saas.document.repository.DocumentRepository;
import com.enterprise.saas.document.storage.MinIOService;
import com.enterprise.saas.tenant.context.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentIngestConsumer {

    private final MinIOService minioService;
    private final DocumentParser documentParser;
    private final DocumentChunker documentChunker;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;

    @RabbitListener(queues = RabbitMQConfig.INGEST_QUEUE)
    @Transactional
    public void processDocumentIngestion(DocumentIngestMessage message) {
        log.info("Received document ingestion event: documentId={}, tenantId={}", 
                message.documentId(), message.tenantId());

        try {
            // Establish tenant context for the worker thread
            TenantContext.setTenantId(message.tenantId());

            Document document = documentRepository.findById(message.documentId())
                    .orElseThrow(() -> new IllegalArgumentException("Document not found: " + message.documentId()));

            document.setStatus(DocumentStatus.PROCESSING);
            documentRepository.save(document);

            // Fetch binary from MinIO and extract text
            String extractedText;
            try (InputStream is = minioService.getFileInputStream(message.fileKey())) {
                extractedText = documentParser.extractText(is);
            }

            if (extractedText.isBlank()) {
                throw new IllegalStateException("Extracted document content is empty or unreadable");
            }

            // Split into semantic overlapping chunks
            List<DocumentChunker.ChunkResult> chunkResults = documentChunker.chunkText(extractedText);

            // Clean any previous chunks if reprocessing
            chunkRepository.deleteAllByTenantIdAndDocumentId(message.tenantId(), message.documentId());

            List<DocumentChunk> chunks = chunkResults.stream()
                    .map(cr -> DocumentChunk.builder()
                            .tenantId(message.tenantId())
                            .documentId(message.documentId())
                            .chunkIndex(cr.index())
                            .content(cr.content())
                            .tokenCount(cr.tokenEstimate())
                            .build())
                    .toList();

            chunkRepository.saveAll(chunks);

            // Update document status to EMBEDDED
            document.setStatus(DocumentStatus.EMBEDDED);
            document.setChunkCount(chunks.size());
            document.setErrorMessage(null);
            documentRepository.save(document);

            log.info("Successfully processed documentId={} into {} chunks for tenantId={}", 
                    message.documentId(), chunks.size(), message.tenantId());

        } catch (Exception ex) {
            log.error("Fatal failure processing documentId={}: {}", message.documentId(), ex.getMessage(), ex);
            handleFailure(message.documentId(), ex.getMessage());
            // Re-throw if retry needed, or allow DLQ routing on unhandled exceptions
            throw new RuntimeException("Document processing error: " + ex.getMessage(), ex);
        } finally {
            TenantContext.clear();
        }
    }

    private void handleFailure(java.util.UUID documentId, String errorMessage) {
        try {
            documentRepository.findById(documentId).ifPresent(doc -> {
                doc.setStatus(DocumentStatus.FAILED);
                doc.setErrorMessage(errorMessage != null ? errorMessage.substring(0, Math.min(1000, errorMessage.length())) : "Unknown error");
                documentRepository.save(doc);
            });
        } catch (Exception e) {
            log.error("Failed to update document status to FAILED for documentId={}", documentId, e);
        }
    }
}

