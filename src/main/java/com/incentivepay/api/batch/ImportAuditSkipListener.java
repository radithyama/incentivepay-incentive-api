package com.incentivepay.api.batch;

import com.incentivepay.api.domain.ImportRowAudit;
import com.incentivepay.api.domain.ImportRowOutcome;
import com.incentivepay.api.repository.ImportRowAuditRepository;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.annotation.BeforeStep;
import org.springframework.stereotype.Component;

@Component
public class ImportAuditSkipListener implements SkipListener<CsvIncentiveEventRow, ValidatedImportRow> {

    private final ImportRowAuditRepository auditRepository;
    private Long jobExecutionId;

    public ImportAuditSkipListener(ImportRowAuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @BeforeStep
    public void beforeStep(StepExecution stepExecution) {
        this.jobExecutionId = stepExecution.getJobExecutionId();
    }

    @Override
    public void onSkipInProcess(CsvIncentiveEventRow item, Throwable t) {
        String externalEventId = (t instanceof RowValidationException rve) ? rve.getExternalEventId() : null;
        auditRepository.save(new ImportRowAudit(jobExecutionId, externalEventId, ImportRowOutcome.FAILED, t.getMessage()));
    }

    @Override
    public void onSkipInRead(Throwable t) {
        auditRepository.save(new ImportRowAudit(jobExecutionId, null, ImportRowOutcome.FAILED,
                "Unparseable CSV row: " + t.getMessage()));
    }

    @Override
    public void onSkipInWrite(ValidatedImportRow item, Throwable t) {
        auditRepository.save(new ImportRowAudit(jobExecutionId, item.externalEventId(), ImportRowOutcome.FAILED, t.getMessage()));
    }
}
