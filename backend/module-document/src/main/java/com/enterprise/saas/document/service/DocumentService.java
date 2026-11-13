package com.enterprise.saas.document.service;

import com.enterprise.saas.document.dto.DocumentDto;
import com.enterprise.saas.document.dto.UploadDocumentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface DocumentService {
    UploadDocumentResponse uploadDocument(MultipartFile file, String title);
    List<DocumentDto> listDocuments();
    DocumentDto getDocument(UUID documentId);
    void deleteDocument(UUID documentId);
}

