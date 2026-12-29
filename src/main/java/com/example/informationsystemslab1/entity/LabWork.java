package com.example.informationsystemslab1.entity;

import com.example.informationsystemslab1.enums.Difficulty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.persistence.annotations.Cache;
import org.eclipse.persistence.annotations.CacheIsolationType;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Cache(isolation = CacheIsolationType.PROTECTED)
public class LabWork {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotNull
    @Embedded
    private Coordinates coordinates;

    @Column(nullable = false)
    private LocalDate creationDate;

    @NotBlank
    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    private Difficulty difficulty;

    // LAZY не работает без EclipseLink weaving
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discipline_id", nullable = false)
    private Discipline discipline;

    @Positive
    @Column(nullable = false)
    private int minimalPoint;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Long personalQualitiesMaximum;

    @Column(nullable = false)
    private int tunedInWork;

    @ManyToMany
    @JoinTable(
            name = "labWork_person",
            joinColumns = @JoinColumn(name = "labWork_id"),
            inverseJoinColumns = @JoinColumn(name = "person_id")
    )
    private Set<Person> authors = new HashSet<>();

}