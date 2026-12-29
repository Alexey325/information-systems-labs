package com.example.informationsystemslab1.entity;

import com.example.informationsystemslab1.enums.ImportStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "import_history")
public class ImportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImportStatus status;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private ApplicationUser initiator;

    @Column(name = "imported_count")
    private Integer importedCount;

    @Column(name = "object_key")
    private String objectKey;
}
