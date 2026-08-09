package com.incentivepay.api.web.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ImportJobSummaryResponse(
        Long jobExecutionId,
        String status,
        LocalDateTime startTime,
        LocalDateTime endTime,
        long readCount,
        long importedCount,
        long skippedDuplicateCount,
        long failedCount,
        List<ImportRowResponse> rows
) {
}
