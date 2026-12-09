package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreatePersonDto;
import com.example.informationsystemslab1.dto.request.importing.PersonImportDto;
import com.example.informationsystemslab1.dto.request.update.UpdatePersonDto;
import com.example.informationsystemslab1.dto.response.PersonResponseDto;
import com.example.informationsystemslab1.entity.Location;
import com.example.informationsystemslab1.entity.Person;
import com.example.informationsystemslab1.enums.Color;
import com.example.informationsystemslab1.enums.Country;
import com.example.informationsystemslab1.event.DataChanged;
import com.example.informationsystemslab1.exception.custom.DuplicateValueException;
import com.example.informationsystemslab1.exception.custom.EntityNotFoundException;
import com.example.informationsystemslab1.exception.custom.ImportRelationConflictException;
import com.example.informationsystemslab1.mapper.PersonMapper;
import com.example.informationsystemslab1.repository.PersonRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.example.informationsystemslab1.event.DataChanged.Resource.LAB_WORKS;
import static com.example.informationsystemslab1.event.DataChanged.Resource.LOCATIONS;
import static com.example.informationsystemslab1.event.DataChanged.Resource.PEOPLE;

@Service
public class PersonService {

    private final PersonRepository personRepository;
    private final LocationService locationService;
    private final PersonMapper personMapper;
    private final ApplicationEventPublisher events;

    public PersonService(
            PersonRepository personRepository,
            LocationService locationService,
            PersonMapper personMapper,
            ApplicationEventPublisher events
    ) {
        this.personRepository = personRepository;
        this.locationService = locationService;
        this.personMapper = personMapper;
        this.events = events;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public PersonResponseDto create(CreatePersonDto dto) {
        requireAvailablePassportId(dto.passportID(), null);
        Location location = locationService.getEntityById(dto.locationId());
        Person saved = saveNewPerson(dto.name(), dto.eyeColor(), dto.hairColor(), location,
                dto.passportID(), dto.nationality());
        personRepository.flush();
        events.publishEvent(new DataChanged(PEOPLE, LOCATIONS));
        return personMapper.toDto(saved);
    }

    private void requireAvailablePassportId(String passportID, Long excludedId) {
        boolean taken = excludedId == null
                ? personRepository.existsByPassportID(passportID)
                : personRepository.existsByPassportIDAndIdNot(passportID, excludedId);
        if (taken) {
            throw new DuplicateValueException("passportID", "A person with this passport ID already exists");
        }
    }

    Set<Person> resolveImportAuthors(List<PersonImportDto> records, int recordNumber) {
        Set<Person> authors = new HashSet<>();
        if (records == null) {
            return authors;
        }

        int authorIndex = 0;
        for (PersonImportDto dto : records) {
            authors.add(resolveImportAuthor(dto, recordNumber, "authors[" + authorIndex + "]"));
            authorIndex++;
        }
        return authors;
    }

    private Person resolveImportAuthor(PersonImportDto dto, int recordNumber, String field) {
        Optional<Person> match;
        try {
            match = personRepository.findByPassportID(dto.passportID());
        } catch (IncorrectResultSizeDataAccessException ex) {
            throw new ImportRelationConflictException(recordNumber, field + ".passportID",
                    "Several authors have this passport ID");
        }
        if (match.isEmpty()) {
            Location location = locationService.findOrCreateForImport(dto.location(), recordNumber, field + ".location");
            return saveNewPerson(dto.name(), dto.eyeColor(), dto.hairColor(), location,
                    dto.passportID(), dto.nationality());
        }

        Person person = match.get();
        if (!matchesAuthorData(person, dto)) {
            throw new ImportRelationConflictException(recordNumber, field,
                    "Author details differ from the existing author with this passport ID");
        }
        return person;
    }

    private boolean matchesAuthorData(Person person, PersonImportDto dto) {
        return Objects.equals(person.getName(), dto.name())
                && person.getEyeColor() == dto.eyeColor()
                && person.getHairColor() == dto.hairColor()
                && person.getNationality() == dto.nationality()
                && locationService.matchesImportLocation(person.getLocation(), dto.location());
    }

    private Person saveNewPerson(String name, Color eyeColor, Color hairColor, Location location,
                                 String passportID, Country nationality) {
        Person person = new Person();
        person.setName(name);
        person.setEyeColor(eyeColor);
        person.setHairColor(hairColor);
        person.setLocation(location);
        person.setPassportID(passportID);
        person.setNationality(nationality);
        return personRepository.save(person);
    }

    public List<PersonResponseDto> findAll() {
        return personRepository.findAll().stream()
                .map(personMapper::toDto)
                .toList();
    }

    public PersonResponseDto findById(Long id) {
        return personMapper.toDto(getEntityById(id));
    }

    private Person getEntityById(Long id) {
        Optional<Person> optionalPerson = personRepository.findById(id);

        if (optionalPerson.isEmpty()) {
            throw new EntityNotFoundException(Person.class, id);
        }

        return optionalPerson.get();
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public PersonResponseDto update(Long id, UpdatePersonDto dto) {
        Person person = getEntityById(id);
        requireAvailablePassportId(dto.passportID(), id);
        Location location = locationService.getEntityById(dto.locationId());

        person.setName(dto.name());
        person.setEyeColor(dto.eyeColor());
        person.setHairColor(dto.hairColor());
        person.setLocation(location);
        person.setPassportID(dto.passportID());
        person.setNationality(dto.nationality());

        Person saved = personRepository.save(person);
        events.publishEvent(new DataChanged(PEOPLE, LOCATIONS, LAB_WORKS));
        return personMapper.toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!personRepository.existsById(id)) {
            throw new EntityNotFoundException(Person.class, id);
        }

        personRepository.deleteById(id);
        events.publishEvent(new DataChanged(PEOPLE, LOCATIONS));
    }

    public Set<Person> findAllByIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }

        List<Person> foundPeople = personRepository.findAllById(ids);

        if (foundPeople.size() != ids.size()) {
            Set<Long> foundIds = foundPeople.stream().map(Person::getId).collect(Collectors.toSet());
            Set<Long> missingIds = new HashSet<>(ids);
            missingIds.removeAll(foundIds);

            throw new EntityNotFoundException(Person.class, missingIds);
        }

        return new HashSet<>(foundPeople);
    }
}
