package com.incentivepay.api.web.dto;

import com.incentivepay.api.domain.AppliesTo;
import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RuleResponse(
        UUID id,
        String name,
        RuleType type,
        AppliesTo appliesTo,
        BigDecimal flatAmount,
        BigDecimal percentage,
        List<TierDto> tiers,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        boolean active
) {
    public static RuleResponse from(IncentiveRule rule) {
        List<TierDto> tiers = rule.getTiers().stream()
                .map(t -> new TierDto(t.getMinAmount(), t.getMaxAmount(), t.getRate()))
                .toList();
        return new RuleResponse(rule.getId(), rule.getName(), rule.getType(), rule.getAppliesTo(),
                rule.getFlatAmount(), rule.getPercentage(), tiers, rule.getEffectiveFrom(), rule.getEffectiveTo(),
                rule.isActive());
    }
}
