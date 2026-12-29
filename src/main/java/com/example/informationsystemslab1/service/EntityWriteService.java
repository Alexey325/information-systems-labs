package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreateDisciplineDto;
import com.example.informationsystemslab1.dto.request.create.CreateLabWorkDto;
import com.example.informationsystemslab1.dto.request.create.CreatePersonDto;
import com.example.informationsystemslab1.dto.request.importing.LabWorkImportDto;
import com.example.informationsystemslab1.dto.request.update.UpdateDisciplineDto;
import com.example.informationsystemslab1.dto.request.update.UpdateLabWorkDto;
import com.example.informationsystemslab1.dto.request.update.UpdatePersonDto;
import com.example.informationsystemslab1.dto.response.DisciplineResponseDto;
import com.example.informationsystemslab1.dto.response.LabWorkResponseDto;
import com.example.informationsystemslab1.dto.response.PersonResponseDto;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class EntityWriteService {

    private final LabWorkService labWorkService;
    private final DisciplineService disciplineService;
    private final PersonService personService;

    private final RetryTemplate retryTemplate = new RetryTemplate(
            RetryPolicy.builder()
                    .maxRetries(2)
                    .delay(Duration.ofMillis(25))
                    .predicate(error -> {
                        Throwable cause = NestedExceptionUtils.getMostSpecificCause(error);
                        return cause instanceof SQLException sqlError
                                && "40001".equals(sqlError.getSQLState());
                    })
                    .build()
    );

    public EntityWriteService(
            LabWorkService labWorkService,
            DisciplineService disciplineService,
            PersonService personService
    ) {
        this.labWorkService = labWorkService;
        this.disciplineService = disciplineService;
        this.personService = personService;
    }

    public LabWorkResponseDto createLabWork(CreateLabWorkDto dto) {
        return retryTemplate.invoke(() -> labWorkService.create(dto));
    }

    public void importLabWorks(List<LabWorkImportDto> records, Long userId, String objectKey, Runnable compensateFile) {
        AtomicBoolean lastAttemptRolledBack = new AtomicBoolean();
        try {
            retryTemplate.invoke(() -> {
                lastAttemptRolledBack.set(false);
                labWorkService.importLabWorks(records, userId, objectKey, () -> lastAttemptRolledBack.set(true));
            });
        } catch (RuntimeException importError) {
            if (lastAttemptRolledBack.get()) {
                compensateFile.run();
            }
            throw importError;
        }
    }

    public DisciplineResponseDto createDiscipline(CreateDisciplineDto dto) {
        return retryTemplate.invoke(() -> disciplineService.create(dto));
    }

    public PersonResponseDto createPerson(CreatePersonDto dto) {
        return retryTemplate.invoke(() -> personService.create(dto));
    }

    public LabWorkResponseDto updateLabWork(Long id, UpdateLabWorkDto dto) {
        return retryTemplate.invoke(() -> labWorkService.update(id, dto));
    }

    public DisciplineResponseDto updateDiscipline(Long id, UpdateDisciplineDto dto) {
        return retryTemplate.invoke(() -> disciplineService.update(id, dto));
    }

    public PersonResponseDto updatePerson(Long id, UpdatePersonDto dto) {
        return retryTemplate.invoke(() -> personService.update(id, dto));
    }

    public void deleteLabWork(Long id) {
        retryTemplate.invoke(() -> labWorkService.delete(id));
    }
}
