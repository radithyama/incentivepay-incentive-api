package com.incentivepay.api.batch;

import com.incentivepay.api.domain.ImportRowAudit;
import com.incentivepay.api.domain.ImportRowOutcome;
import com.incentivepay.api.repository.ImportRowAuditRepository;
import com.incentivepay.api.repository.IncentiveEventRepository;
import com.incentivepay.api.service.IncentiveEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.annotation.BeforeStep;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

/**
 * Business-level outcomes (duplicate / not found / rule not applicable) are
 * caught here and recorded as audit rows rather than rethrown, so one bad
 * row never fails the whole chunk - only structurally malformed rows
 * (caught earlier in {@link CsvRowProcessor}) go through Batch's skip policy.
 */
@Component
public class IncentiveEventItemWriter implements ItemWriter<ValidatedImportRow> {

    private static final Logger log = LoggerFactory.getLogger(IncentiveEventItemWriter.class);

    private final IncentiveEventService incentiveEventService;
    private final IncentiveEventRepository incentiveEventRepository;
    private final ImportRowAuditRepository auditRepository;
    private Long jobExecutionId;

    public IncentiveEventItemWriter(IncentiveEventService incentiveEventService,
                                     IncentiveEventRepository incentiveEventRepository,
                                     ImportRowAuditRepository auditRepository) {
        this.incentiveEventService = incentiveEventService;
        this.incentiveEventRepository = incentiveEventRepository;
        this.auditRepository = auditRepository;
    }

    @BeforeStep
    public void beforeStep(StepExecution stepExecution) {
        this.jobExecutionId = stepExecution.getJobExecutionId();
    }

    @Override
    public void write(Chunk<? extends ValidatedImportRow> chunk) {
        for (ValidatedImportRow row : chunk) {
            writeOne(row);
        }
    }

    private void writeOne(ValidatedImportRow row) {
        if (incentiveEventRepository.existsByExternalEventId(row.externalEventId())) {
            audit(row.externalEventId(), ImportRowOutcome.SKIPPED_DUPLICATE, "externalEventId already imported");
            return;
        }
        try {
            incentiveEventService.submitEvent(row.externalEventId(), row.participantExternalRef(), row.ruleId(),
                    row.eventType(), row.amount(), row.occurredAt(), jobExecutionId);
            audit(row.externalEventId(), ImportRowOutcome.IMPORTED, null);
        } catch (RuntimeException e) {
            log.warn("Row {} failed during import: {}", row.externalEventId(), e.getMessage());
            audit(row.externalEventId(), ImportRowOutcome.FAILED, e.getMessage());
        }
    }

    private void audit(String externalEventId, ImportRowOutcome outcome, String reason) {
        auditRepository.save(new ImportRowAudit(jobExecutionId, externalEventId, outcome, reason));
    }
}
