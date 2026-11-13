package com.enterprise.saas.rag.service;

import com.enterprise.saas.rag.dto.ChatQueryRequest;
import com.enterprise.saas.rag.dto.ChatQueryResponse;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

public interface RagService {
    ChatQueryResponse executeChat(ChatQueryRequest request, UUID userId);
    void streamChat(ChatQueryRequest request, UUID userId, SseEmitter emitter);
}

