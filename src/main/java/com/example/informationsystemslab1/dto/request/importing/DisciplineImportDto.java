package com.example.informationsystemslab1.dto.request.importing;

import jakarta.validation.constraints.NotBlank;

public record DisciplineImportDto(
        @NotBlank String name
) {
}
