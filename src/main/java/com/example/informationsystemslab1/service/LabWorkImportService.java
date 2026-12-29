package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.importing.LabWorkImportDto;
import com.example.informationsystemslab1.enums.ImportStatus;
import com.example.informationsystemslab1.storage.S3ImportFileStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.JacksonIOException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class LabWorkImportService {

    private static final Logger log = LoggerFactory.getLogger(LabWorkImportService.class);

    private final JsonMapper jsonMapper;
    private final ApplicationUserService userService;
    private final EntityWriteService entityWriteService;
    private final ImportHistoryService importHistoryService;
    private final Optional<S3ImportFileStorage> fileStorage;

    public LabWorkImportService(
            JsonMapper jsonMapper,
            ApplicationUserService userService,
            EntityWriteService entityWriteService,
            ImportHistoryService importHistoryService,
            Optional<S3ImportFileStorage> fileStorage
    ) {
        this.jsonMapper = jsonMapper;
        this.userService = userService;
        this.entityWriteService = entityWriteService;
        this.importHistoryService = importHistoryService;
        this.fileStorage = fileStorage;
    }

    public void importFile(MultipartFile file, String username) {
        Long userId = userService.getByUsername(username).id();
        try {
            List<LabWorkImportDto> records = readImportFile(file);
            String objectKey = fileStorage.map(storage -> saveImportFile(storage, file)).orElse(null);
            entityWriteService.importLabWorks(records, userId, objectKey, () -> deleteImportFile(objectKey));
        } catch (RuntimeException importError) {
            try {
                importHistoryService.saveResult(userId, ImportStatus.FAILED, null, null);
            } catch (RuntimeException historyError) {
                log.error("Could not save failed import history for user {}", userId, historyError);
            }
            throw importError;
        }
    }

    private String saveImportFile(S3ImportFileStorage storage, MultipartFile file) {
        String objectKey = "imports/" + UUID.randomUUID() + ".json";
        try {
            storage.save(objectKey, file.getBytes());
            return objectKey;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read import file", ex);
        }
    }

    private void deleteImportFile(String objectKey) {
        if (objectKey == null) {
            return;
        }

        try {
            fileStorage.ifPresent(storage -> storage.delete(objectKey));
        } catch (RuntimeException cleanupError) {
            log.error("Could not delete import file {} after database rollback", objectKey, cleanupError);
        }
    }

    private List<LabWorkImportDto> readImportFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Import file is empty");
        }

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
}
