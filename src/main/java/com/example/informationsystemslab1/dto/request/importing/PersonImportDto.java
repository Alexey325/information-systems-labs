package com.example.informationsystemslab1.dto.request.importing;

import com.example.informationsystemslab1.enums.Color;
import com.example.informationsystemslab1.enums.Country;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PersonImportDto(
        @NotBlank String name,
        Color eyeColor,
        Color hairColor,
        @NotNull @Valid LocationImportDto location,
        @NotBlank @Size(max = 24) String passportID,
        @NotNull Country nationality
) {
}
