package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.importing.LabWorkImportDto;
import com.example.informationsystemslab1.enums.ImportStatus;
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

@Service
public class LabWorkImportService {

    private static final Logger log = LoggerFactory.getLogger(LabWorkImportService.class);

    private final JsonMapper jsonMapper;
    private final ApplicationUserService userService;
    private final EntityWriteService entityWriteService;
    private final ImportHistoryService importHistoryService;

    public LabWorkImportService(
            JsonMapper jsonMapper,
            ApplicationUserService userService,
            EntityWriteService entityWriteService,
            ImportHistoryService importHistoryService
    ) {
        this.jsonMapper = jsonMapper;
        this.userService = userService;
        this.entityWriteService = entityWriteService;
        this.importHistoryService = importHistoryService;
    }

    public void importFile(MultipartFile file, String username) {
        Long userId = userService.getByUsername(username).id();
        try {
            entityWriteService.importLabWorks(readImportFile(file), userId);
        } catch (RuntimeException importError) {
            try {
                importHistoryService.saveResult(userId, ImportStatus.FAILED, null);
            } catch (RuntimeException historyError) {
                log.error("Could not save failed import history for user {}", userId, historyError);
            }
            throw importError;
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
