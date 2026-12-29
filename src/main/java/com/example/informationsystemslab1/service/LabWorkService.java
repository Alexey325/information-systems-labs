package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreateLabWorkDto;
import com.example.informationsystemslab1.dto.request.importing.LabWorkImportDto;
import com.example.informationsystemslab1.dto.request.update.UpdateLabWorkDto;
import com.example.informationsystemslab1.dto.response.LabWorkResponseDto;
import com.example.informationsystemslab1.dto.response.operations.NameCountDto;
import com.example.informationsystemslab1.entity.Discipline;
import com.example.informationsystemslab1.entity.LabWork;
import com.example.informationsystemslab1.entity.Person;
import com.example.informationsystemslab1.enums.ImportStatus;
import com.example.informationsystemslab1.event.DataChanged;
import com.example.informationsystemslab1.exception.custom.DuplicateValueException;
import com.example.informationsystemslab1.exception.custom.EntityNotFoundException;
import com.example.informationsystemslab1.exception.custom.ImportRelationConflictException;
import com.example.informationsystemslab1.exception.custom.InvalidImportDataException;
import com.example.informationsystemslab1.mapper.LabWorkMapper;
import com.example.informationsystemslab1.repository.LabWorkRepository;
import jakarta.validation.Validator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.example.informationsystemslab1.event.DataChanged.Resource.DISCIPLINES;
import static com.example.informationsystemslab1.event.DataChanged.Resource.LAB_WORKS;
import static com.example.informationsystemslab1.event.DataChanged.Resource.LOCATIONS;
import static com.example.informationsystemslab1.event.DataChanged.Resource.PEOPLE;

@Service
public class LabWorkService {

    private static final int HARDEST_COUNT = 3;
    private static final long NO_EXCLUDED_WORK_ID = 0L;
    private static final String DUPLICATE_NAME = "A lab work with this name already exists in the discipline";

    private final LabWorkRepository labWorkRepository;
    private final DisciplineService disciplineService;
    private final PersonService personService;
    private final LabWorkMapper labWorkMapper;
    private final ApplicationEventPublisher events;
    private final Validator validator;
    private final ImportHistoryService importHistoryService;
    private final ImportFileOperationService fileOperationService;

    public LabWorkService(
            LabWorkRepository labWorkRepository,
            DisciplineService disciplineService,
            PersonService personService,
            LabWorkMapper labWorkMapper,
            ApplicationEventPublisher events,
            Validator validator,
            ImportHistoryService importHistoryService,
            ImportFileOperationService fileOperationService
    ) {
        this.labWorkRepository = labWorkRepository;
        this.disciplineService = disciplineService;
        this.personService = personService;
        this.labWorkMapper = labWorkMapper;
        this.events = events;
        this.validator = validator;
        this.importHistoryService = importHistoryService;
        this.fileOperationService = fileOperationService;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public LabWorkResponseDto create(CreateLabWorkDto dto) {
        Discipline discipline = disciplineService.getEntityById(dto.disciplineId());
        requireAvailableName(discipline.getId(), dto.name(), NO_EXCLUDED_WORK_ID);
        Set<Person> authors = personService.findAllByIds(dto.authorsIds());
        LabWork saved = saveNewLabWork(labWorkMapper.toEntity(dto), discipline, authors);
        labWorkRepository.flush();
        events.publishEvent(new DataChanged(LAB_WORKS, DISCIPLINES, PEOPLE));
        return labWorkMapper.toDto(saved);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void importLabWorks(List<LabWorkImportDto> records, Long userId, String objectKey, Runnable onRollback) {
        registerRollbackCallback(onRollback);
        if (objectKey != null) {
            fileOperationService.lockInProgress(objectKey);
        }
        validateImportRecords(records);

        int recordNumber = 1;
        for (LabWorkImportDto record : records) {
            Discipline discipline = disciplineService.findOrCreateForImport(record.discipline().name(), recordNumber);
            if (isNameTaken(discipline.getId(), record.name(), NO_EXCLUDED_WORK_ID)) {
                throw new ImportRelationConflictException(recordNumber, "name", DUPLICATE_NAME);
            }
            Set<Person> authors = personService.resolveImportAuthors(record.authors(), recordNumber);
            saveNewLabWork(labWorkMapper.toEntity(record), discipline, authors);
            recordNumber++;
        }

        importHistoryService.saveResult(userId, ImportStatus.SUCCESS, records.size(), objectKey);
        if (objectKey != null) {
            fileOperationService.remove(objectKey);
        }
        if (!records.isEmpty()) {
            events.publishEvent(new DataChanged(LAB_WORKS, DISCIPLINES, PEOPLE, LOCATIONS));
        }
    }

    private void registerRollbackCallback(Runnable onRollback) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    onRollback.run();
                }
            }
        });
    }

    private boolean isNameTaken(Long disciplineId, String name, long excludedId) {
        return disciplineId != null
                && !labWorkRepository.findConflictingNameIds(disciplineId, name, excludedId, PageRequest.of(0, 1))
                        .isEmpty();
    }

    private void requireAvailableName(Long disciplineId, String name, long excludedId) {
        if (isNameTaken(disciplineId, name, excludedId)) {
            throw new DuplicateValueException("name", DUPLICATE_NAME);
        }
    }

    private void validateImportRecords(List<LabWorkImportDto> records) {
        int recordNumber = 1;
        for (LabWorkImportDto record : records) {
            var violations = validator.validate(record);
            if (!violations.isEmpty()) {
                throw new InvalidImportDataException(recordNumber, violations);
            }
            recordNumber++;
        }
    }

    private LabWork saveNewLabWork(LabWork labWork, Discipline discipline, Set<Person> authors) {
        labWork.setDiscipline(discipline);
        labWork.setAuthors(authors);
        labWork.setCreationDate(LocalDate.now());
        discipline.setLabsCount(discipline.getLabsCount() + 1);
        return labWorkRepository.save(labWork);
    }

    public Page<LabWorkResponseDto> findAll(String name, String description, Pageable pageable) {
        return labWorkRepository.findAllFiltered(name, description, pageable)
                .map(labWorkMapper::toDto);
    }

    public LabWorkResponseDto findById(Long id) {
        return labWorkMapper.toDto(getEntityById(id));
    }

    private LabWork getEntityById(Long id) {
        Optional<LabWork> optionalLabWork = labWorkRepository.findById(id);

        if (optionalLabWork.isEmpty()) {
            throw new EntityNotFoundException(LabWork.class, id);
        }

        return optionalLabWork.get();
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public LabWorkResponseDto update(Long labWorkId, UpdateLabWorkDto dto) {
        LabWork labWork = getEntityById(labWorkId);
        Discipline oldDiscipline = labWork.getDiscipline();
        Discipline newDiscipline = disciplineService.getEntityById(dto.disciplineId());
        requireAvailableName(newDiscipline.getId(), dto.name(), labWorkId);

        labWork.getCoordinates().setX(dto.coordinates().x());
        labWork.getCoordinates().setY(dto.coordinates().y());

        labWork.setName(dto.name());
        labWork.setDescription(dto.description());
        labWork.setDifficulty(dto.difficulty());
        labWork.setMinimalPoint(dto.minimalPoint());
        labWork.setPersonalQualitiesMaximum(dto.personalQualitiesMaximum());
        labWork.setTunedInWork(dto.tunedInWork());

        if (!oldDiscipline.getId().equals(newDiscipline.getId())) {
            oldDiscipline.setLabsCount(oldDiscipline.getLabsCount() - 1);
            newDiscipline.setLabsCount(newDiscipline.getLabsCount() + 1);
        }

        labWork.setDiscipline(newDiscipline);
        labWork.setAuthors(personService.findAllByIds(dto.authorsIds()));

        LabWork saved = labWorkRepository.save(labWork);
        events.publishEvent(new DataChanged(LAB_WORKS, DISCIPLINES, PEOPLE));
        return labWorkMapper.toDto(saved);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void delete(Long id) {
        LabWork labWork = getEntityById(id);
        Discipline discipline = labWork.getDiscipline();
        discipline.setLabsCount(discipline.getLabsCount() - 1);

        labWorkRepository.delete(labWork);
        events.publishEvent(new DataChanged(LAB_WORKS, DISCIPLINES, PEOPLE));
    }


    //обработка специальных операций

    public LabWorkResponseDto findMaxedByTunedInWork() {
        Optional<LabWork> optionalMaxedByTunedInWork = labWorkRepository.findFirstByOrderByTunedInWorkDesc();

        if (optionalMaxedByTunedInWork.isEmpty()) {
            throw new EntityNotFoundException(LabWork.class);
        }

        return labWorkMapper.toDto(optionalMaxedByTunedInWork.get());
    }

    public List<NameCountDto> countGroupedByName() {
        return labWorkRepository.countGroupedByNameRaw().stream()
                .map(row -> new NameCountDto((String) row[0], (Long) row[1]))
                .toList();
    }

    public List<LabWorkResponseDto> findByMinimalPointGreaterThan(int minimalPoint) {
        return labWorkRepository.findByMinimalPointGreaterThan(minimalPoint).stream()
                .map(labWorkMapper::toDto)
                .toList();
    }

    @Transactional
    public List<LabWorkResponseDto> addHardestToDiscipline(Long disciplineId) {
        Discipline targetDiscipline = disciplineService.getEntityById(disciplineId);

        List<LabWork> hardest = labWorkRepository.findAll().stream()
                .filter(l -> l.getDifficulty() != null)
                .filter(l -> !l.getDiscipline().getId().equals(disciplineId))
                .sorted(Comparator.comparing((LabWork l) -> l.getDifficulty().getWeight()).reversed())
                .limit(HARDEST_COUNT)
                .toList();

        for (LabWork labWork : hardest) {
            requireAvailableName(disciplineId, labWork.getName(), NO_EXCLUDED_WORK_ID);
            Discipline oldDiscipline = labWork.getDiscipline();
            oldDiscipline.setLabsCount(oldDiscipline.getLabsCount() - 1);
            targetDiscipline.setLabsCount(targetDiscipline.getLabsCount() + 1);
            labWork.setDiscipline(targetDiscipline);
        }

        if (hardest.isEmpty()) {
            return List.of();
        }

        List<LabWork> saved = labWorkRepository.saveAll(hardest);
        events.publishEvent(new DataChanged(LAB_WORKS, DISCIPLINES));
        return saved.stream()
                .map(labWorkMapper::toDto)
                .toList();
    }
}
