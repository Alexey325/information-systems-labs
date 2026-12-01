package com.example.informationsystemslab1.mapper;

import com.example.informationsystemslab1.dto.CoordinatesDto;
import com.example.informationsystemslab1.dto.ref.DisciplineRefDto;
import com.example.informationsystemslab1.dto.ref.PersonRefDto;
import com.example.informationsystemslab1.dto.request.create.CreateLabWorkDto;
import com.example.informationsystemslab1.dto.request.importing.LabWorkImportDto;
import com.example.informationsystemslab1.dto.response.LabWorkResponseDto;
import com.example.informationsystemslab1.entity.Coordinates;
import com.example.informationsystemslab1.entity.Discipline;
import com.example.informationsystemslab1.entity.LabWork;
import com.example.informationsystemslab1.entity.Person;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LabWorkMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "creationDate", ignore = true)
    @Mapping(target = "discipline", ignore = true)
    @Mapping(target = "authors", ignore = true)
    LabWork toEntity(CreateLabWorkDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "creationDate", ignore = true)
    @Mapping(target = "discipline", ignore = true)
    @Mapping(target = "authors", ignore = true)
    LabWork toEntity(LabWorkImportDto dto);

    Coordinates toEntity(CoordinatesDto coordinates);

    LabWorkResponseDto toDto(LabWork labWork);

    CoordinatesDto toDto(Coordinates coordinates);

    DisciplineRefDto toRefDto(Discipline discipline);

    PersonRefDto toRefDto(Person person);
}
