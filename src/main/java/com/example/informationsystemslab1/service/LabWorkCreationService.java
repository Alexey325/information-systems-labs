package com.example.informationsystemslab1.service;

import com.example.informationsystemslab1.dto.request.create.CreateLabWorkDto;
import com.example.informationsystemslab1.dto.response.LabWorkResponseDto;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.time.Duration;

@Service
public class LabWorkCreationService {

    private final LabWorkService labWorkService;
    private final RetryTemplate retryTemplate = new RetryTemplate(
            RetryPolicy.builder()
                    .maxRetries(1)
                    .delay(Duration.ZERO)
                    .predicate(error -> {
                        Throwable cause = NestedExceptionUtils.getMostSpecificCause(error);
                        return cause instanceof SQLException sqlError
                                && "40001".equals(sqlError.getSQLState());
                    })
                    .build()
    );

    public LabWorkCreationService(LabWorkService labWorkService) {
        this.labWorkService = labWorkService;
    }

    public LabWorkResponseDto createWithRetry(CreateLabWorkDto dto) {
        return retryTemplate.invoke(() -> labWorkService.create(dto));
    }
}
