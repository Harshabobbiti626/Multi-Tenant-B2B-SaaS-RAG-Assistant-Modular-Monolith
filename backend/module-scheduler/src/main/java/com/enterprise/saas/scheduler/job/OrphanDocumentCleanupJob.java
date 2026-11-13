package com.enterprise.saas.scheduler.job;

import com.enterprise.saas.document.model.Document;
import com.enterprise.saas.document.model.DocumentStatus;
import com.enterprise.saas.document.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@DisallowConcurrentExecution
@RequiredArgsConstructor
public class OrphanDocumentCleanupJob implements Job {

    private final DocumentRepository documentRepository;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) {
        log.info("Executing OrphanDocumentCleanupJob...");
        Instant cutoff = Instant.now().minus(2, ChronoUnit.HOURS);

        List<Document> allDocs = documentRepository.findAll();
        int recovered = 0;

        for (Document doc : allDocs) {
            if ((doc.getStatus() == DocumentStatus.QUEUED || doc.getStatus() == DocumentStatus.PROCESSING)
                    && doc.getUpdatedAt() != null && doc.getUpdatedAt().isBefore(cutoff)) {
                
                log.warn("Detected stuck document: id={}, status={}, lastUpdated={}. Marking as FAILED.",
                        doc.getId(), doc.getStatus(), doc.getUpdatedAt());
                
                doc.setStatus(DocumentStatus.FAILED);
                doc.setErrorMessage("Processing timed out after 2 hours in " + doc.getStatus() + " state");
                documentRepository.save(doc);
                recovered++;
            }
        }

        log.info("OrphanDocumentCleanupJob finished. Recovered {} stuck documents.", recovered);
    }
}

