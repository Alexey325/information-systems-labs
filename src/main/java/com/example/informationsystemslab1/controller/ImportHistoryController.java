package com.example.informationsystemslab1.controller;

import com.example.informationsystemslab1.dto.response.ImportHistoryResponseDto;
import com.example.informationsystemslab1.service.ImportHistoryService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @GetMapping(path = "/{id}/file", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<InputStreamResource> getFile(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        String attachment = ContentDisposition.attachment().filename("import-" + id + ".json").build().toString();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment)
                .cacheControl(CacheControl.noStore())
                .body(new InputStreamResource(importHistoryService.getFile(id, principal)));
    }
}
