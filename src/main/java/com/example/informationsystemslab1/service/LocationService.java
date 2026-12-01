package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreateLocationDto;
import com.example.informationsystemslab1.dto.request.importing.LocationImportDto;
import com.example.informationsystemslab1.dto.request.update.UpdateLocationDto;
import com.example.informationsystemslab1.dto.response.LocationResponseDto;
import com.example.informationsystemslab1.entity.Location;
import com.example.informationsystemslab1.event.DataChanged;
import com.example.informationsystemslab1.exception.custom.EntityInUseException;
import com.example.informationsystemslab1.exception.custom.EntityNotFoundException;
import com.example.informationsystemslab1.exception.custom.ImportRelationConflictException;
import com.example.informationsystemslab1.mapper.LocationMapper;
import com.example.informationsystemslab1.repository.LocationRepository;
import com.example.informationsystemslab1.repository.PersonRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.example.informationsystemslab1.event.DataChanged.Resource.LOCATIONS;
import static com.example.informationsystemslab1.event.DataChanged.Resource.PEOPLE;

@Service
public class LocationService {

    private final LocationRepository locationRepository;
    private final PersonRepository personRepository;
    private final LocationMapper locationMapper;
    private final ApplicationEventPublisher events;

    public LocationService(
            LocationRepository locationRepository,
            PersonRepository personRepository,
            LocationMapper locationMapper,
            ApplicationEventPublisher events
    ) {
        this.locationRepository = locationRepository;
        this.personRepository = personRepository;
        this.locationMapper = locationMapper;
        this.events = events;
    }

    @Transactional
    public LocationResponseDto create(CreateLocationDto dto) {
        Location saved = saveNewLocation(dto.x(), dto.y(), dto.z(), dto.name());
        locationRepository.flush();
        events.publishEvent(new DataChanged(LOCATIONS));
        return locationMapper.toDto(saved);
    }

    Location findOrCreateForImport(LocationImportDto dto, int recordNumber, String field) {
        Optional<Location> match;
        try {
            match = locationRepository.findByXAndYAndZAndName(dto.x(), dto.y(), dto.z(), dto.name());
        } catch (IncorrectResultSizeDataAccessException ex) {
            throw new ImportRelationConflictException(recordNumber, field,
                    "Several locations match these coordinates and name");
        }
        return match.orElseGet(() -> saveNewLocation(dto.x(), dto.y(), dto.z(), dto.name()));
    }

    boolean matchesImportLocation(Location location, LocationImportDto dto) {
        return Objects.equals(location.getX(), dto.x())
                && Objects.equals(location.getY(), dto.y())
                && Objects.equals(location.getZ(), dto.z())
                && Objects.equals(location.getName(), dto.name());
    }

    private Location saveNewLocation(Float x, Long y, Integer z, String name) {
        Location location = new Location();
        location.setX(x);
        location.setY(y);
        location.setZ(z);
        location.setName(name);
        return locationRepository.save(location);
    }

    public List<LocationResponseDto> findAll() {
        return locationRepository.findAll().stream()
                .map(locationMapper::toDto)
                .toList();
    }

    public LocationResponseDto findById(Long id) {
        return locationMapper.toDto(getEntityById(id));
    }

    public Location getEntityById(Long id) {
        Optional<Location> optionalLocation = locationRepository.findById(id);

        if (optionalLocation.isEmpty()) {
            throw new EntityNotFoundException(Location.class, id);
        }

        return optionalLocation.get();
    }

    @Transactional
    public LocationResponseDto update(Long id, UpdateLocationDto dto) {
        Location location = getEntityById(id);

        location.setX(dto.x());
        location.setY(dto.y());
        location.setZ(dto.z());
        location.setName(dto.name());

        Location saved = locationRepository.save(location);
        events.publishEvent(new DataChanged(LOCATIONS, PEOPLE));
        return locationMapper.toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!locationRepository.existsById(id)) {
            throw new EntityNotFoundException(Location.class, id);
        }

        // location у Person @NotNull — удалить локацию, на которую ещё ссылаются Person, нельзя
        if (personRepository.existsByLocationId(id)) {
            throw new EntityInUseException(Location.class, id);
        }

        locationRepository.deleteById(id);
        events.publishEvent(new DataChanged(LOCATIONS));
    }
}
