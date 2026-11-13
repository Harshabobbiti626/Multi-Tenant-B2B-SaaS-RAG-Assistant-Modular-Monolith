package com.enterprise.saas.rag.retrieval;

import java.util.UUID;

public record HybridSearchResult(
    UUID chunkId,
    UUID documentId,
    String documentTitle,
    Integer chunkIndex,
    String content,
    Double score
) {}

