package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.storage.S3ImportFileStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "app.storage.s3.enabled", havingValue = "true")
public class ImportFileCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(ImportFileCleanupJob.class);

    private final ImportFileOperationService fileOperationService;
    private final S3ImportFileStorage fileStorage;
    private final long recoveryMinAgeSeconds;

    public ImportFileCleanupJob(
            ImportFileOperationService fileOperationService,
            S3ImportFileStorage fileStorage,
            @Value("${app.storage.s3.recovery-min-age-seconds:120}") long recoveryMinAgeSeconds
    ) {
        this.fileOperationService = fileOperationService;
        this.fileStorage = fileStorage;
        this.recoveryMinAgeSeconds = recoveryMinAgeSeconds;
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void cleanPendingFiles() {
        reconcileStaleOperations();
        for (String objectKey : fileOperationService.findPendingCleanupKeys()) {
            try {
                fileStorage.delete(objectKey);
                fileOperationService.remove(objectKey);
            } catch (RuntimeException cleanupError) {
                log.warn("Could not clean up import file {}. Will retry on the next pass", objectKey, cleanupError);
            }
        }
    }

    private void reconcileStaleOperations() {
        Instant cutoff = Instant.now().minusSeconds(recoveryMinAgeSeconds);
        for (String objectKey : fileOperationService.findStaleInProgressKeys(cutoff)) {
            try {
                fileOperationService.reconcile(objectKey, cutoff);
            } catch (RuntimeException reconciliationError) {
                log.warn("Could not reconcile import file {}. Will retry on the next pass", objectKey, reconciliationError);
            }
        }
    }
}
