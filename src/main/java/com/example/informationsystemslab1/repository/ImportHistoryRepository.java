package com.example.informationsystemslab1.repository;

import com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto;
import com.example.informationsystemslab1.entity.ImportHistory;
import com.example.informationsystemslab1.enums.ImportStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ImportHistoryRepository extends JpaRepository<ImportHistory, Long> {

    boolean existsByObjectKeyAndStatus(String objectKey, ImportStatus status);

    Optional<ImportHistory> findByIdAndInitiatorId(Long id, Long initiatorId);

    @Query("""
            SELECT new com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto(
                h.id, h.status, h.initiator.username, h.importedCount,
                CASE WHEN h.status = com.example.informationsystemslab1.enums.ImportStatus.SUCCESS
                    AND h.objectKey IS NOT NULL THEN TRUE ELSE FALSE END
            )
            FROM ImportHistory h
            ORDER BY h.id DESC
            """)
    List<ImportHistoryResponseDto> findHistory();

    @Query("""
            SELECT new com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto(
                h.id, h.status, h.initiator.username, h.importedCount,
                CASE WHEN h.status = com.example.informationsystemslab1.enums.ImportStatus.SUCCESS
                    AND h.objectKey IS NOT NULL THEN TRUE ELSE FALSE END
            )
            FROM ImportHistory h
            WHERE h.initiator.id = :initiatorId
            ORDER BY h.id DESC
            """)
    List<ImportHistoryResponseDto> findHistoryByInitiatorId(@Param("initiatorId") Long initiatorId);
}
