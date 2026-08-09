package com.incentivepay.api.batch;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Runs the bulk-import job synchronously (JobLauncher's default TaskExecutor
 * is a SyncTaskExecutor) so the HTTP response carries the finished summary -
 * simplest thing that works for demo-sized CSVs; a truly huge file would
 * want an async job + polling, noted as a stretch in BACKLOG.md.
 */
@Service
public class ImportJobLauncherService {

    private final JobLauncher jobLauncher;
    private final Job incentiveEventImportJob;

    public ImportJobLauncherService(JobLauncher jobLauncher, Job incentiveEventImportJob) {
        this.jobLauncher = jobLauncher;
        this.incentiveEventImportJob = incentiveEventImportJob;
    }

    public JobExecution runImport(MultipartFile file) throws Exception {
        Path tempFile = Files.createTempFile("incentive-import-", ".csv");
        try {
            file.transferTo(tempFile);
            var jobParameters = new JobParametersBuilder()
                    .addString("input.file.path", tempFile.toAbsolutePath().toString())
                    .addString("input.file.name", file.getOriginalFilename())
                    .addLong("run.timestamp", System.currentTimeMillis())
                    .toJobParameters();
            return jobLauncher.run(incentiveEventImportJob, jobParameters);
        } finally {
            deleteQuietly(tempFile);
        }
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Best-effort cleanup of a temp file; leaving it behind isn't a correctness issue.
        }
    }
}
