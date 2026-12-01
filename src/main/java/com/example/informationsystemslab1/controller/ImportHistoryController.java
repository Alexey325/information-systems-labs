package com.example.informationsystemslab1.controller;

import com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto;
import com.example.informationsystemslab1.service.ImportHistoryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/import-history")
public class ImportHistoryController {

    private final ImportHistoryService importHistoryService;

    public ImportHistoryController(ImportHistoryService importHistoryService) {
        this.importHistoryService = importHistoryService;
    }

    @GetMapping
    public List<ImportHistoryResponseDto> findHistory(@AuthenticationPrincipal UserDetails principal) {
        return importHistoryService.findHistory(principal);
    }
}
