package com.incentivepay.api.web.dto;

import com.incentivepay.api.domain.ImportRowAudit;
import com.incentivepay.api.domain.ImportRowOutcome;

public record ImportRowResponse(String externalEventId, ImportRowOutcome outcome, String reason) {
    public static ImportRowResponse from(ImportRowAudit audit) {
        return new ImportRowResponse(audit.getExternalEventId(), audit.getOutcome(), audit.getReason());
    }
}
