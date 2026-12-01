package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto;
import com.example.informationsystemslab1.entity.ImportHistory;
import com.example.informationsystemslab1.enums.ImportStatus;
import com.example.informationsystemslab1.enums.Role;
import com.example.informationsystemslab1.repository.ApplicationUserRepository;
import com.example.informationsystemslab1.repository.ImportHistoryRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ImportHistoryService {

    private final ImportHistoryRepository importHistoryRepository;
    private final ApplicationUserRepository userRepository;
    private final ApplicationUserService userService;

    public ImportHistoryService(
            ImportHistoryRepository importHistoryRepository,
            ApplicationUserRepository userRepository,
            ApplicationUserService userService
    ) {
        this.importHistoryRepository = importHistoryRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Transactional
    public void saveResult(Long userId, ImportStatus status, Integer importedCount) {
        ImportHistory history = new ImportHistory();
        history.setInitiator(userRepository.getReferenceById(userId));
        history.setStatus(status);
        history.setImportedCount(importedCount);
        importHistoryRepository.save(history);
    }

    public List<ImportHistoryResponseDto> findHistory(UserDetails principal) {
        String adminAuthority = "ROLE_" + Role.ADMIN.name();
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(authority -> adminAuthority.equals(authority.getAuthority()));

        if (isAdmin) {
            return importHistoryRepository.findHistory();
        }

        Long initiatorId = userService.getByUsername(principal.getUsername()).id();
        return importHistoryRepository.findHistoryByInitiatorId(initiatorId);
    }
}
