package com.example.informationsystemslab1.dto.request.importing;

import com.example.informationsystemslab1.dto.CoordinatesDto;
import com.example.informationsystemslab1.enums.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record LabWorkImportDto(
        @NotBlank String name,
        @NotNull @Valid CoordinatesDto coordinates,
        @NotBlank String description,
        Difficulty difficulty,
        @Positive int minimalPoint,
        @NotNull @Positive Long personalQualitiesMaximum,
        int tunedInWork,
        @NotNull @Valid DisciplineImportDto discipline,
        List<@NotNull @Valid PersonImportDto> authors
) {
}
