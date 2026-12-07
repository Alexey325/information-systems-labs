package com.example.informationsystemslab1.controller;

import com.example.informationsystemslab1.dto.request.create.CreateLabWorkDto;
import com.example.informationsystemslab1.dto.request.update.UpdateLabWorkDto;
import com.example.informationsystemslab1.dto.response.LabWorkResponseDto;
import com.example.informationsystemslab1.dto.response.operations.NameCountDto;
import com.example.informationsystemslab1.service.LabWorkCreationService;
import com.example.informationsystemslab1.service.LabWorkImportService;
import com.example.informationsystemslab1.service.LabWorkService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/labworks")
public class LabWorkController {

    private final LabWorkService labWorkService;
    private final LabWorkCreationService labWorkCreationService;
    private final LabWorkImportService labWorkImportService;

    public LabWorkController(
            LabWorkService labWorkService,
            LabWorkCreationService labWorkCreationService,
            LabWorkImportService labWorkImportService
    ) {
        this.labWorkService = labWorkService;
        this.labWorkCreationService = labWorkCreationService;
        this.labWorkImportService = labWorkImportService;
    }

    @PostMapping
    public ResponseEntity<LabWorkResponseDto> create(@Valid @RequestBody CreateLabWorkDto dto) {
        LabWorkResponseDto created = labWorkCreationService.createWithRetry(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> uploadImportFile(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal
    ) {
        labWorkImportService.importFile(file, principal.getUsername());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Page<LabWorkResponseDto>> getAllLabWorks(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String description,
            Pageable pageable
    ) {
        return ResponseEntity.ok(labWorkService.findAll(name, description, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LabWorkResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(labWorkService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LabWorkResponseDto> update(@PathVariable Long id, @Valid @RequestBody UpdateLabWorkDto dto) {
        LabWorkResponseDto updated = labWorkService.update(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        labWorkService.delete(id);
        return ResponseEntity.noContent().build();
    }


    //обработка специальных операций

    @GetMapping("/max-tuned-in-work")
    public ResponseEntity<LabWorkResponseDto> getMaxedByTunedInWork() {
        LabWorkResponseDto maxedByTunedInWork = labWorkService.findMaxedByTunedInWork();
        return ResponseEntity.ok(maxedByTunedInWork);
    }

    @GetMapping("/grouped-by-name")
    public ResponseEntity<List<NameCountDto>> getGroupedByName() {
        return ResponseEntity.ok(labWorkService.countGroupedByName());
    }

    @GetMapping("/minimal-point-greater-than")
    public ResponseEntity<List<LabWorkResponseDto>> getByMinimalPointGreaterThan(@RequestParam int minimalPoint) {
        return ResponseEntity.ok(labWorkService.findByMinimalPointGreaterThan(minimalPoint));
    }

    @PostMapping("/add-hardest-to-discipline")
    public ResponseEntity<List<LabWorkResponseDto>> addHardestToDiscipline(@RequestParam Long disciplineId) {
        return ResponseEntity.ok(labWorkService.addHardestToDiscipline(disciplineId));
    }

}
