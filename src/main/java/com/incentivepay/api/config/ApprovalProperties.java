package com.incentivepay.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "incentivepay.approval")
public class ApprovalProperties {

    /** Disbursements at or below this computed amount auto-approve; above it, they require an approver. */
    private BigDecimal autoApproveThreshold = new BigDecimal("500.00");

    public BigDecimal getAutoApproveThreshold() {
        return autoApproveThreshold;
    }

    public void setAutoApproveThreshold(BigDecimal autoApproveThreshold) {
        this.autoApproveThreshold = autoApproveThreshold;
    }
}
