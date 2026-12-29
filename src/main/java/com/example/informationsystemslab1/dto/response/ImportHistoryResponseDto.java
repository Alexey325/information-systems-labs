package com.example.informationsystemslab1.dto.response;

import com.example.informationsystemslab1.enums.ImportStatus;

public record ImportHistoryResponseDto(
        Long id,
        ImportStatus status,
        String username,
        Integer importedCount,
        boolean hasFile
) {
}
