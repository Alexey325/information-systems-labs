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
    private final ImportFileOperationService fileOperationService;
    private final Optional<S3ImportFileStorage> fileStorage;

    public LabWorkImportService(
            JsonMapper jsonMapper,
            ApplicationUserService userService,
            EntityWriteService entityWriteService,
            ImportHistoryService importHistoryService,
            ImportFileOperationService fileOperationService,
            Optional<S3ImportFileStorage> fileStorage
    ) {
        this.jsonMapper = jsonMapper;
        this.userService = userService;
        this.entityWriteService = entityWriteService;
        this.importHistoryService = importHistoryService;
        this.fileOperationService = fileOperationService;
        this.fileStorage = fileStorage;
    }

    public void importFile(MultipartFile file, String username) {
        Long userId = userService.getByUsername(username).id();
        try {
            List<LabWorkImportDto> records = readImportFile(file);
            importRecords(records, userId, file);
        } catch (RuntimeException importError) {
            try {
                importHistoryService.saveResult(userId, ImportStatus.FAILED, null, null);
            } catch (RuntimeException historyError) {
                log.error("Could not save failed import history for user {}", userId, historyError);
            }
            throw importError;
        }
    }

    private void importRecords(List<LabWorkImportDto> records, Long userId, MultipartFile file) {
        if (fileStorage.isEmpty()) {
            entityWriteService.importLabWorks(records, userId, null, () -> {});
            return;
        }

        String objectKey = "imports/" + UUID.randomUUID() + ".json";
        try {
            saveImportFile(fileStorage.get(), file, objectKey);
            entityWriteService.importLabWorks(records, userId, objectKey, () -> deleteImportFile(objectKey));
        } finally {
            fileOperationService.finish(objectKey);
        }
    }

    private void saveImportFile(S3ImportFileStorage storage, MultipartFile file, String objectKey) {
        byte[] contents;
        try {
            contents = file.getBytes();
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read import file", ex);
        }

        fileOperationService.start(objectKey);
        try {
            storage.save(objectKey, contents);
        } catch (RuntimeException uploadError) {
            markCleanupPending(objectKey);
            throw uploadError;
        }
    }

    private void deleteImportFile(String objectKey) {
        try {
            fileStorage.orElseThrow().delete(objectKey);
            fileOperationService.remove(objectKey);
        } catch (RuntimeException cleanupError) {
            log.error("Could not complete cleanup of import file {} after database rollback", objectKey, cleanupError);
            markCleanupPending(objectKey);
        }
    }

    private void markCleanupPending(String objectKey) {
        try {
            fileOperationService.markCleanupPending(objectKey);
        } catch (RuntimeException journalError) {
            log.error("Could not mark import file {} for cleanup", objectKey, journalError);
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
