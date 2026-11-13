package com.enterprise.saas.document.service;

import com.enterprise.saas.document.dto.DocumentDto;
import com.enterprise.saas.document.dto.UploadDocumentResponse;
import com.enterprise.saas.document.model.Document;
import com.enterprise.saas.document.model.DocumentStatus;
import com.enterprise.saas.document.queue.DocumentIngestMessage;
import com.enterprise.saas.document.queue.DocumentIngestProducer;
import com.enterprise.saas.document.repository.DocumentChunkRepository;
import com.enterprise.saas.document.repository.DocumentRepository;
import com.enterprise.saas.document.storage.MinIOService;
import com.enterprise.saas.tenant.context.TenantContext;
import com.enterprise.saas.tenant.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final MinIOService minioService;
    private final TenantService tenantService;
    private final DocumentIngestProducer ingestProducer;

    @Override
    @Transactional
    public UploadDocumentResponse uploadDocument(MultipartFile file, String title) {
        UUID tenantId = TenantContext.getRequiredTenantId();

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Cannot upload empty file");
        }

        // Validate storage quota
        tenantService.validateStorageCapacity(tenantId, file.getSize());

        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.bin";
        String docTitle = (title != null && !title.isBlank()) ? title : originalFilename;
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        String fileKey = String.format("tenants/%s/%s-%s", tenantId, UUID.randomUUID(), originalFilename);

        try {
            // Upload to MinIO
            try (InputStream is = file.getInputStream()) {
                minioService.uploadFile(fileKey, is, file.getSize(), contentType);
            }

            // Calculate SHA-256 checksum
            String checksum;
            try (InputStream is = file.getInputStream()) {
                checksum = DigestUtils.md5DigestAsHex(is);
            }

            Document document = Document.builder()
                    .tenantId(tenantId)
                    .title(docTitle)
                    .fileKey(fileKey)
                    .mimeType(contentType)
                    .fileSize(file.getSize())
                    .status(DocumentStatus.QUEUED)
                    .checksumSha256(checksum)
                    .build();

            Document saved = documentRepository.save(document);
            tenantService.recordStorageUsage(tenantId, file.getSize());

            // Dispatch message to RabbitMQ async worker
            ingestProducer.publishIngestTask(new DocumentIngestMessage(
                    saved.getId(),
                    tenantId,
                    fileKey,
                    contentType,
                    docTitle,
                    0
            ));

            log.info("Document registered and queued: id={}, title={}, tenantId={}", 
                    saved.getId(), docTitle, tenantId);

            return new UploadDocumentResponse(
                    saved.getId(),
                    saved.getTitle(),
                    saved.getFileSize(),
                    saved.getStatus(),
                    "Document uploaded successfully and queued for asynchronous background processing"
            );
        } catch (Exception e) {
            log.error("Failed to upload document", e);
            throw new RuntimeException("Document upload failed: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentDto> listDocuments() {
        UUID tenantId = TenantContext.getRequiredTenantId();
        return documentRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId)
                .stream()
                .map(DocumentDto::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentDto getDocument(UUID documentId) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        return documentRepository.findByIdAndTenantId(documentId, tenantId)
                .map(DocumentDto::fromEntity)
                .orElseThrow(() -> new NoSuchElementException("Document not found: " + documentId));
    }

    @Override
    @Transactional
    public void deleteDocument(UUID documentId) {
        UUID tenantId = TenantContext.getRequiredTenantId();
        Document document = documentRepository.findByIdAndTenantId(documentId, tenantId)
                .orElseThrow(() -> new NoSuchElementException("Document not found: " + documentId));

        // Delete from MinIO
        minioService.deleteFile(document.getFileKey());

        // Delete chunks
        chunkRepository.deleteAllByTenantIdAndDocumentId(tenantId, documentId);

        // Deduct storage quota
        tenantService.recordStorageUsage(tenantId, -document.getFileSize());

        // Delete metadata
        documentRepository.delete(document);
        log.info("Deleted document id={} for tenantId={}", documentId, tenantId);
    }
}

