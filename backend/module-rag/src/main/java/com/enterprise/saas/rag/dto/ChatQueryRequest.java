package com.enterprise.saas.rag.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record ChatQueryRequest(
    UUID sessionId,

    @NotBlank(message = "Message query cannot be empty")
    String query
) {}

