package com.example.informationsystemslab1.entity;

import com.example.informationsystemslab1.enums.ImportFileOperationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "import_file_operation")
public class ImportFileOperation {

    @Id
    @Column(name = "object_key")
    private String objectKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ImportFileOperationStatus status;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant updatedAt;

    protected ImportFileOperation() {
    }

    public ImportFileOperation(String objectKey) {
        this.objectKey = objectKey;
        this.status = ImportFileOperationStatus.IN_PROGRESS;
        this.updatedAt = Instant.now();
    }

    public boolean isInProgress() {
        return status == ImportFileOperationStatus.IN_PROGRESS;
    }

    public boolean isStaleInProgress(Instant cutoff) {
        return isInProgress() && !updatedAt.isAfter(cutoff);
    }

    public void markCleanupPending() {
        status = ImportFileOperationStatus.CLEANUP_PENDING;
        updatedAt = Instant.now();
    }
}
