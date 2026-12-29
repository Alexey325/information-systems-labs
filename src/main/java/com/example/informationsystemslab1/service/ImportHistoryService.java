package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto;
import com.example.informationsystemslab1.entity.ImportHistory;
import com.example.informationsystemslab1.enums.ImportStatus;
import com.example.informationsystemslab1.enums.Role;
import com.example.informationsystemslab1.repository.ApplicationUserRepository;
import com.example.informationsystemslab1.repository.ImportHistoryRepository;
import com.example.informationsystemslab1.storage.S3ImportFileStorage;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

@Service
public class ImportHistoryService {

    private final ImportHistoryRepository importHistoryRepository;
    private final ApplicationUserRepository userRepository;
    private final ApplicationUserService userService;
    private final Optional<S3ImportFileStorage> fileStorage;

    public ImportHistoryService(
            ImportHistoryRepository importHistoryRepository,
            ApplicationUserRepository userRepository,
            ApplicationUserService userService,
            Optional<S3ImportFileStorage> fileStorage
    ) {
        this.importHistoryRepository = importHistoryRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.fileStorage = fileStorage;
    }

    @Transactional
    public void saveResult(Long userId, ImportStatus status, Integer importedCount, String objectKey) {
        ImportHistory history = new ImportHistory();
        history.setInitiator(userRepository.getReferenceById(userId));
        history.setStatus(status);
        history.setImportedCount(importedCount);
        history.setObjectKey(objectKey);
        importHistoryRepository.save(history);
    }

    public List<ImportHistoryResponseDto> findHistory(UserDetails principal) {
        if (isAdmin(principal)) {
            return importHistoryRepository.findHistory();
        }

        Long initiatorId = userService.getByUsername(principal.getUsername()).id();
        return importHistoryRepository.findHistoryByInitiatorId(initiatorId);
    }

    public InputStream getFile(Long id, UserDetails principal) {
        Optional<ImportHistory> history;
        if (isAdmin(principal)) {
            history = importHistoryRepository.findById(id);
        } else {
            Long initiatorId = userService.getByUsername(principal.getUsername()).id();
            history = importHistoryRepository.findByIdAndInitiatorId(id, initiatorId);
        }

        String objectKey = history
                .filter(entry -> entry.getStatus() == ImportStatus.SUCCESS)
                .map(ImportHistory::getObjectKey)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import file not found"));
        S3ImportFileStorage storage = fileStorage.orElseThrow(() ->
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Object storage is not configured"));
        return storage.get(objectKey);
    }

    private boolean isAdmin(UserDetails principal) {
        String adminAuthority = "ROLE_" + Role.ADMIN.name();
        return principal.getAuthorities().stream()
                .anyMatch(authority -> adminAuthority.equals(authority.getAuthority()));
    }
}
