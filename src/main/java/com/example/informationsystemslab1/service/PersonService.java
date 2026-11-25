package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreatePersonDto;
import com.example.informationsystemslab1.dto.request.update.UpdatePersonDto;
import com.example.informationsystemslab1.dto.response.PersonResponseDto;
import com.example.informationsystemslab1.entity.Location;
import com.example.informationsystemslab1.entity.Person;
import com.example.informationsystemslab1.event.DataChanged;
import com.example.informationsystemslab1.exception.custom.EntityNotFoundException;
import com.example.informationsystemslab1.mapper.PersonMapper;
import com.example.informationsystemslab1.repository.PersonRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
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

    @Transactional
    public PersonResponseDto create(CreatePersonDto dto) {
        Location location = locationService.getEntityById(dto.locationId());

        Person person = new Person();
        person.setName(dto.name());
        person.setEyeColor(dto.eyeColor());
        person.setHairColor(dto.hairColor());
        person.setLocation(location);
        person.setPassportID(dto.passportID());
        person.setNationality(dto.nationality());

        Person saved = personRepository.saveAndFlush(person);
        events.publishEvent(new DataChanged(PEOPLE, LOCATIONS));
        return personMapper.toDto(saved);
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

    @Transactional
    public PersonResponseDto update(Long id, UpdatePersonDto dto) {
        Person person = getEntityById(id);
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
