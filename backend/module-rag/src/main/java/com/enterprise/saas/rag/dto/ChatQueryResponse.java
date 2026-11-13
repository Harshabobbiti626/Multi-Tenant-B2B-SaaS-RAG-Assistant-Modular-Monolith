package com.enterprise.saas.rag.dto;

import java.util.List;
import java.util.UUID;

public record ChatQueryResponse(
    UUID sessionId,
    String answer,
    List<CitationDto> citations
) {
    public record CitationDto(
        UUID chunkId,
        UUID documentId,
        String documentTitle,
        Integer chunkIndex,
        String snippet
    ) {}
}

