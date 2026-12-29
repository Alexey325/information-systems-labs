package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.entity.ImportFileOperation;
import com.example.informationsystemslab1.enums.ImportFileOperationStatus;
import com.example.informationsystemslab1.enums.ImportStatus;
import com.example.informationsystemslab1.repository.ImportFileOperationRepository;
import com.example.informationsystemslab1.repository.ImportHistoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ImportFileOperationService {

    private final ImportFileOperationRepository repository;
    private final ImportHistoryRepository historyRepository;
    private final Set<String> activeKeys = ConcurrentHashMap.newKeySet();

    public ImportFileOperationService(ImportFileOperationRepository repository, ImportHistoryRepository historyRepository) {
        this.repository = repository;
        this.historyRepository = historyRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED)
    public void start(String objectKey) {
        activeKeys.add(objectKey);
        repository.save(new ImportFileOperation(objectKey));
    }

    public void finish(String objectKey) {
        activeKeys.remove(objectKey);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockInProgress(String objectKey) {
        repository.findForUpdate(objectKey)
                .filter(ImportFileOperation::isInProgress)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Import file operation is no longer active"));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED)
    public void markCleanupPending(String objectKey) {
        repository.findById(objectKey).ifPresent(ImportFileOperation::markCleanupPending);
    }

    @Transactional(readOnly = true)
    public List<String> findPendingCleanupKeys() {
        return repository.findObjectKeysByStatus(ImportFileOperationStatus.CLEANUP_PENDING);
    }

    @Transactional(readOnly = true)
    public List<String> findStaleInProgressKeys(Instant cutoff) {
        return repository.findStaleKeys(ImportFileOperationStatus.IN_PROGRESS, cutoff);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reconcile(String objectKey, Instant cutoff) {
        if (activeKeys.contains(objectKey)) {
            return;
        }

        repository.findUnlockedForUpdate(objectKey)
                .filter(operation -> operation.isStaleInProgress(cutoff))
                .ifPresent(operation -> {
                    if (historyRepository.existsByObjectKeyAndStatus(objectKey, ImportStatus.SUCCESS)) {
                        repository.delete(operation);
                    } else {
                        operation.markCleanupPending();
                    }
                });
    }

    @Transactional
    public void remove(String objectKey) {
        repository.deleteById(objectKey);
    }
}
