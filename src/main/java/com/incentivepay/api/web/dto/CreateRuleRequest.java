package com.incentivepay.api.web.dto;

import com.incentivepay.api.domain.AppliesTo;
import com.incentivepay.api.domain.RuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreateRuleRequest(
        @NotBlank String name,
        @NotNull RuleType type,
        @NotNull AppliesTo appliesTo,
        @NotNull LocalDate effectiveFrom,
        BigDecimal flatAmount,
        BigDecimal percentage,
        List<TierDto> tiers
) {
}
