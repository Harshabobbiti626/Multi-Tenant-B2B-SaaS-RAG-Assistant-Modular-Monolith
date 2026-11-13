package com.enterprise.saas.document.queue;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentIngestProducer {

    private final RabbitTemplate rabbitTemplate;

    public void publishIngestTask(DocumentIngestMessage message) {
        log.info("Publishing document ingestion task for documentId: {}, tenantId: {}",
                message.documentId(), message.tenantId());
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.DOCUMENT_EXCHANGE,
                RabbitMQConfig.INGEST_ROUTING_KEY,
                message
        );
    }
}

