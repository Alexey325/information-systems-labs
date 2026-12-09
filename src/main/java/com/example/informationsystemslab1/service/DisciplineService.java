package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreateDisciplineDto;
import com.example.informationsystemslab1.dto.request.update.UpdateDisciplineDto;
import com.example.informationsystemslab1.dto.response.DisciplineResponseDto;
import com.example.informationsystemslab1.entity.Discipline;
import com.example.informationsystemslab1.event.DataChanged;
import com.example.informationsystemslab1.exception.custom.DuplicateValueException;
import com.example.informationsystemslab1.exception.custom.EntityInUseException;
import com.example.informationsystemslab1.exception.custom.EntityNotFoundException;
import com.example.informationsystemslab1.exception.custom.ImportRelationConflictException;
import com.example.informationsystemslab1.mapper.DisciplineMapper;
import com.example.informationsystemslab1.repository.DisciplineRepository;
import com.example.informationsystemslab1.repository.LabWorkRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static com.example.informationsystemslab1.event.DataChanged.Resource.DISCIPLINES;
import static com.example.informationsystemslab1.event.DataChanged.Resource.LAB_WORKS;

@Service
public class DisciplineService {

    private final DisciplineRepository disciplineRepository;
    private final LabWorkRepository labWorkRepository;
    private final DisciplineMapper disciplineMapper;
    private final ApplicationEventPublisher events;

    public DisciplineService(
            DisciplineRepository disciplineRepository,
            LabWorkRepository labWorkRepository,
            DisciplineMapper disciplineMapper,
            ApplicationEventPublisher events
    ) {
        this.disciplineRepository = disciplineRepository;
        this.labWorkRepository = labWorkRepository;
        this.disciplineMapper = disciplineMapper;
        this.events = events;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public DisciplineResponseDto create(CreateDisciplineDto dto) {
        requireAvailableName(dto.name(), null);
        Discipline saved = saveNewDiscipline(dto.name());
        disciplineRepository.flush();
        events.publishEvent(new DataChanged(DISCIPLINES));
        return disciplineMapper.toDto(saved);
    }

    Discipline findOrCreateForImport(String name, int recordNumber) {
        Optional<Discipline> match;
        try {
            match = disciplineRepository.findByNormalizedName(name);
        } catch (IncorrectResultSizeDataAccessException ex) {
            throw new ImportRelationConflictException(recordNumber, "discipline.name",
                    "Several disciplines have this name");
        }
        return match.orElseGet(() -> saveNewDiscipline(name));
    }

    private void requireAvailableName(String name, Long excludedId) {
        boolean taken;
        try {
            taken = disciplineRepository.findByNormalizedName(name)
                    .filter(discipline -> !discipline.getId().equals(excludedId))
                    .isPresent();
        } catch (IncorrectResultSizeDataAccessException ex) {
            taken = true;
        }
        if (taken) {
            throw new DuplicateValueException("name", "A discipline with this name already exists");
        }
    }

    private Discipline saveNewDiscipline(String name) {
        Discipline discipline = new Discipline();
        discipline.setName(name);
        discipline.setLabsCount(0);
        return disciplineRepository.save(discipline);
    }

    public List<DisciplineResponseDto> findAll() {
        return disciplineRepository.findAll().stream()
                .map(disciplineMapper::toDto)
                .toList();
    }

    public DisciplineResponseDto findById(Long id) {
        return disciplineMapper.toDto(getEntityById(id));
    }

    public Discipline getEntityById(Long id) {
        Optional<Discipline> optionalDiscipline = disciplineRepository.findById(id);

        if (optionalDiscipline.isEmpty()) {
            throw new EntityNotFoundException(Discipline.class, id);
        }

        return optionalDiscipline.get();
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public DisciplineResponseDto update(Long id, UpdateDisciplineDto dto) {
        Discipline discipline = getEntityById(id);
        requireAvailableName(dto.name(), id);
        discipline.setName(dto.name());

        Discipline saved = disciplineRepository.save(discipline);
        events.publishEvent(new DataChanged(DISCIPLINES, LAB_WORKS));
        return disciplineMapper.toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!disciplineRepository.existsById(id)) {
            throw new EntityNotFoundException(Discipline.class, id);
        }

        // discipline у LabWork @NotNull — удалить дисциплину, на которую ещё ссылаются LabWork, нельзя
        if (labWorkRepository.existsByDisciplineId(id)) {
            throw new EntityInUseException(Discipline.class, id);
        }

        disciplineRepository.deleteById(id);
        events.publishEvent(new DataChanged(DISCIPLINES));
    }
}
