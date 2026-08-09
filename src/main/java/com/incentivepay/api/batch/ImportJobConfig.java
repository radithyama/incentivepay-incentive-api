package com.incentivepay.api.batch;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class ImportJobConfig {

    public static final String JOB_NAME = "incentiveEventImportJob";
    private static final int CHUNK_SIZE = 100;
    private static final String[] CSV_COLUMNS = {
            "participantId", "ruleId", "eventType", "amount", "externalEventId", "occurredAt"
    };

    @Bean
    @org.springframework.batch.core.configuration.annotation.StepScope
    public FlatFileItemReader<CsvIncentiveEventRow> incentiveEventCsvReader(
            @Value("#{jobParameters['input.file.path']}") String filePath) {
        return new FlatFileItemReaderBuilder<CsvIncentiveEventRow>()
                .name("incentiveEventCsvReader")
                .resource(new FileSystemResource(filePath))
                .linesToSkip(1)
                .delimited()
                .names(CSV_COLUMNS)
                .targetType(CsvIncentiveEventRow.class)
                .build();
    }

    @Bean
    public Step importIncentiveEventsStep(JobRepository jobRepository,
                                           PlatformTransactionManager transactionManager,
                                           FlatFileItemReader<CsvIncentiveEventRow> incentiveEventCsvReader,
                                           ItemProcessor<CsvIncentiveEventRow, ValidatedImportRow> csvRowProcessor,
                                           ItemWriter<ValidatedImportRow> incentiveEventItemWriter,
                                           ImportAuditSkipListener auditSkipListener) {
        return new StepBuilder("importIncentiveEventsStep", jobRepository)
                .<CsvIncentiveEventRow, ValidatedImportRow>chunk(CHUNK_SIZE, transactionManager)
                .reader(incentiveEventCsvReader)
                .processor(csvRowProcessor)
                .writer(incentiveEventItemWriter)
                .faultTolerant()
                .skip(RowValidationException.class)
                .skipLimit(Integer.MAX_VALUE)
                .listener((org.springframework.batch.core.SkipListener<CsvIncentiveEventRow, ValidatedImportRow>) auditSkipListener)
                .build();
    }

    @Bean
    public Job incentiveEventImportJob(JobRepository jobRepository, Step importIncentiveEventsStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .start(importIncentiveEventsStep)
                .build();
    }
}
