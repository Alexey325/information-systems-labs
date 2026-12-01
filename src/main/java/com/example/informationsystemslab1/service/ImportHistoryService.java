package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto;
import com.example.informationsystemslab1.enums.Role;
import com.example.informationsystemslab1.repository.ImportHistoryRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ImportHistoryService {

    private final ImportHistoryRepository importHistoryRepository;
    private final ApplicationUserService userService;

    public ImportHistoryService(ImportHistoryRepository importHistoryRepository, ApplicationUserService userService) {
        this.importHistoryRepository = importHistoryRepository;
        this.userService = userService;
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
