package com.incentivepay.api.web;

import com.incentivepay.api.batch.ImportJobConfig;
import com.incentivepay.api.batch.ImportJobLauncherService;
import com.incentivepay.api.domain.ImportRowOutcome;
import com.incentivepay.api.repository.ImportRowAuditRepository;
import com.incentivepay.api.web.dto.ImportJobSummaryResponse;
import com.incentivepay.api.web.dto.ImportRowResponse;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Bulk CSV import (PRD 6.1) - the direct receipt for the Spring Batch / audit-logging CV bullet. */
@RestController
@RequestMapping("/v1/imports")
public class ImportController {

    private static final int MAX_ROWS_IN_RESPONSE = 500;

    private final ImportJobLauncherService jobLauncherService;
    private final ImportRowAuditRepository auditRepository;
    private final JobExplorer jobExplorer;

    public ImportController(ImportJobLauncherService jobLauncherService, ImportRowAuditRepository auditRepository,
                             JobExplorer jobExplorer) {
        this.jobLauncherService = jobLauncherService;
        this.auditRepository = auditRepository;
        this.jobExplorer = jobExplorer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ImportJobSummaryResponse upload(@RequestParam("file") MultipartFile file) {
        try {
            JobExecution execution = jobLauncherService.runImport(file);
            return toSummary(execution);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Import job failed to run: " + e.getMessage(), e);
        }
    }

    @GetMapping
    public List<ImportJobSummaryResponse> listRecent() {
        return jobExplorer.getJobInstances(ImportJobConfig.JOB_NAME, 0, 20).stream()
                .map(JobInstance::getInstanceId)
                .flatMap(id -> jobExplorer.getJobExecutions(jobExplorer.getJobInstance(id)).stream())
                .map(this::toSummary)
                .toList();
    }

    @GetMapping("/{jobExecutionId}")
    public ImportJobSummaryResponse get(@PathVariable Long jobExecutionId) {
        JobExecution execution = jobExplorer.getJobExecution(jobExecutionId);
        if (execution == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No import job execution " + jobExecutionId);
        }
        return toSummary(execution);
    }

    private ImportJobSummaryResponse toSummary(JobExecution execution) {
        long readCount = execution.getStepExecutions().stream().mapToLong(StepExecution::getReadCount).sum();
        Long id = execution.getId();
        long imported = auditRepository.countByJobExecutionIdAndOutcome(id, ImportRowOutcome.IMPORTED);
        long skippedDuplicate = auditRepository.countByJobExecutionIdAndOutcome(id, ImportRowOutcome.SKIPPED_DUPLICATE);
        long failed = auditRepository.countByJobExecutionIdAndOutcome(id, ImportRowOutcome.FAILED);

        List<ImportRowResponse> rows = auditRepository.findByJobExecutionId(id).stream()
                .filter(a -> a.getOutcome() != ImportRowOutcome.IMPORTED)
                .limit(MAX_ROWS_IN_RESPONSE)
                .map(ImportRowResponse::from)
                .toList();

        return new ImportJobSummaryResponse(
                id,
                execution.getStatus().toString(),
                execution.getStartTime(),
                execution.getEndTime(),
                readCount,
                imported,
                skippedDuplicate,
                failed,
                rows
        );
    }
}
