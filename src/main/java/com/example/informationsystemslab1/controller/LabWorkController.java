package com.example.informationsystemslab1.controller;

import com.example.informationsystemslab1.dto.request.create.CreateLabWorkDto;
import com.example.informationsystemslab1.dto.request.importing.LabWorkImportDto;
import com.example.informationsystemslab1.dto.request.update.UpdateLabWorkDto;
import com.example.informationsystemslab1.dto.response.LabWorkResponseDto;
import com.example.informationsystemslab1.dto.response.operations.NameCountDto;
import com.example.informationsystemslab1.service.LabWorkService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.JacksonIOException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/labworks")
public class LabWorkController {

    private final LabWorkService labWorkService;
    private final JsonMapper jsonMapper;

    public LabWorkController(LabWorkService labWorkService, JsonMapper jsonMapper) {
        this.labWorkService = labWorkService;
        this.jsonMapper = jsonMapper;
    }

    @PostMapping
    public ResponseEntity<LabWorkResponseDto> create(@Valid @RequestBody CreateLabWorkDto dto) {
        LabWorkResponseDto created = labWorkService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> uploadImportFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Import file is empty");
        }

        labWorkService.importLabWorks(readImportFile(file));
        return ResponseEntity.noContent().build();
    }

    private List<LabWorkImportDto> readImportFile(MultipartFile file) {
        try (var input = file.getInputStream()) {
            List<LabWorkImportDto> records = jsonMapper.readValue(
                    input,
                    new TypeReference<List<LabWorkImportDto>>() {}
            );
            if (records == null || records.stream().anyMatch(Objects::isNull)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Import file must contain a JSON array of lab works");
            }
            return records;
        } catch (IOException | JacksonIOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read import file", ex);
        } catch (JacksonException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON import file", ex);
        }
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
