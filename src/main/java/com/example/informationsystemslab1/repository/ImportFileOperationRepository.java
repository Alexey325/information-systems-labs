package com.example.informationsystemslab1.repository;

import com.example.informationsystemslab1.entity.ImportFileOperation;
import com.example.informationsystemslab1.enums.ImportFileOperationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface ImportFileOperationRepository extends JpaRepository<ImportFileOperation, String> {

    @Query("""
            SELECT operation.objectKey FROM ImportFileOperation operation
            WHERE operation.status = :status
            ORDER BY operation.updatedAt, operation.objectKey
            """)
    List<String> findObjectKeysByStatus(@Param("status") ImportFileOperationStatus status);

    @Query("""
            SELECT operation.objectKey FROM ImportFileOperation operation
            WHERE operation.status = :status AND operation.updatedAt <= :cutoff
            ORDER BY operation.updatedAt, operation.objectKey
            """)
    List<String> findStaleKeys(@Param("status") ImportFileOperationStatus status, @Param("cutoff") Instant cutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT operation FROM ImportFileOperation operation WHERE operation.objectKey = :objectKey")
    Optional<ImportFileOperation> findForUpdate(@Param("objectKey") String objectKey);

    @Query(value = """
            SELECT object_key, status, updated_at FROM import_file_operation
            WHERE object_key = ?1
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<ImportFileOperation> findUnlockedForUpdate(String objectKey);
}
