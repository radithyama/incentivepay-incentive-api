package com.incentivepay.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/**
 * One marginal bracket of a {@link RuleType#TIERED} rule: the portion of the
 * event amount in [minAmount, maxAmount) is paid out at {@code rate}, the
 * same way a tax bracket works. {@code maxAmount == null} means unbounded.
 */
@Embeddable
public class RuleTier {

    @Column(name = "tier_min_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "tier_max_amount", precision = 19, scale = 2)
    private BigDecimal maxAmount;

    @Column(name = "tier_rate", nullable = false, precision = 9, scale = 6)
    private BigDecimal rate;

    protected RuleTier() {
        // JPA
    }

    public RuleTier(BigDecimal minAmount, BigDecimal maxAmount, BigDecimal rate) {
        if (minAmount == null || rate == null) {
            throw new IllegalArgumentException("minAmount and rate are required");
        }
        if (maxAmount != null && maxAmount.compareTo(minAmount) <= 0) {
            throw new IllegalArgumentException("maxAmount must be greater than minAmount");
        }
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.rate = rate;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public BigDecimal getRate() {
        return rate;
    }
}
