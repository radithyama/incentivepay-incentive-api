package com.incentivepay.api.batch;

import com.incentivepay.api.domain.ImportRowAudit;
import com.incentivepay.api.domain.ImportRowOutcome;
import com.incentivepay.api.repository.ImportRowAuditRepository;
import com.incentivepay.api.repository.IncentiveEventRepository;
import com.incentivepay.api.service.IncentiveEventService;
import com.incentivepay.api.service.ParticipantNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.item.Chunk;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncentiveEventItemWriterTest {

    @Mock
    private IncentiveEventService incentiveEventService;
    @Mock
    private IncentiveEventRepository incentiveEventRepository;
    @Mock
    private ImportRowAuditRepository auditRepository;

    private IncentiveEventItemWriter writer;

    @BeforeEach
    void setUp() {
        writer = new IncentiveEventItemWriter(incentiveEventService, incentiveEventRepository, auditRepository);
        JobExecution jobExecution = new JobExecution(new JobInstance(1L, "incentiveEventImportJob"), new JobParameters());
        jobExecution.setId(42L);
        StepExecution stepExecution = new StepExecution("importIncentiveEventsStep", jobExecution);
        writer.beforeStep(stepExecution);
    }

    private ValidatedImportRow row(String externalEventId) {
        return new ValidatedImportRow(externalEventId, "EMP-1", UUID.randomUUID(), "SALE",
                new BigDecimal("100.00"), Instant.now());
    }

    @Test
    void recordsImportedWhenSubmissionSucceeds() throws Exception {
        when(incentiveEventRepository.existsByExternalEventId("evt-1")).thenReturn(false);

        writer.write(Chunk.of(row("evt-1")));

        ArgumentCaptor<ImportRowAudit> captor = ArgumentCaptor.forClass(ImportRowAudit.class);
        org.mockito.Mockito.verify(auditRepository).save(captor.capture());
        assertThat(captor.getValue().getOutcome()).isEqualTo(ImportRowOutcome.IMPORTED);
        assertThat(captor.getValue().getJobExecutionId()).isEqualTo(42L);
    }

    @Test
    void skipsDuplicateWithoutCallingSubmitEvent() {
        when(incentiveEventRepository.existsByExternalEventId("evt-1")).thenReturn(true);

        writer.write(Chunk.of(row("evt-1")));

        org.mockito.Mockito.verifyNoInteractions(incentiveEventService);
        ArgumentCaptor<ImportRowAudit> captor = ArgumentCaptor.forClass(ImportRowAudit.class);
        org.mockito.Mockito.verify(auditRepository).save(captor.capture());
        assertThat(captor.getValue().getOutcome()).isEqualTo(ImportRowOutcome.SKIPPED_DUPLICATE);
    }

    @Test
    void recordsFailedWithoutHaltingWhenBusinessValidationThrows() {
        when(incentiveEventRepository.existsByExternalEventId("evt-1")).thenReturn(false);
        doThrow(new ParticipantNotFoundException("EMP-1"))
                .when(incentiveEventService).submitEvent(eq("evt-1"), anyString(), any(), anyString(), any(), any(), eq(42L));

        writer.write(Chunk.of(row("evt-1")));

        ArgumentCaptor<ImportRowAudit> captor = ArgumentCaptor.forClass(ImportRowAudit.class);
        org.mockito.Mockito.verify(auditRepository).save(captor.capture());
        assertThat(captor.getValue().getOutcome()).isEqualTo(ImportRowOutcome.FAILED);
        assertThat(captor.getValue().getReason()).contains("EMP-1");
    }

    @Test
    void oneFailingRowDoesNotStopOthersInTheSameChunk() {
        when(incentiveEventRepository.existsByExternalEventId("evt-fail")).thenReturn(false);
        when(incentiveEventRepository.existsByExternalEventId("evt-ok")).thenReturn(false);
        doThrow(new ParticipantNotFoundException("EMP-1"))
                .when(incentiveEventService).submitEvent(eq("evt-fail"), anyString(), any(), anyString(), any(), any(), eq(42L));

        writer.write(Chunk.of(row("evt-fail"), row("evt-ok")));

        org.mockito.Mockito.verify(incentiveEventService).submitEvent(eq("evt-ok"), anyString(), any(), anyString(), any(), any(), eq(42L));
        org.mockito.Mockito.verify(auditRepository, org.mockito.Mockito.times(2)).save(any());
    }
}
