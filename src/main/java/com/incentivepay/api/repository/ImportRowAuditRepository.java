package com.incentivepay.api.repository;

import com.incentivepay.api.domain.ImportRowAudit;
import com.incentivepay.api.domain.ImportRowOutcome;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ImportRowAuditRepository extends JpaRepository<ImportRowAudit, UUID> {

    List<ImportRowAudit> findByJobExecutionId(Long jobExecutionId);

    long countByJobExecutionIdAndOutcome(Long jobExecutionId, ImportRowOutcome outcome);
}
