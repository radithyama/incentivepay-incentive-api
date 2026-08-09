package com.incentivepay.api.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "incentive_rules")
public class IncentiveRule {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RuleType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AppliesTo appliesTo;

    /** Used when type == FLAT: a fixed amount paid per event. */
    @Column(precision = 19, scale = 2)
    private BigDecimal flatAmount;

    /** Used when type == PERCENTAGE: applied to the event's saleValue. */
    @Column(precision = 9, scale = 6)
    private BigDecimal percentage;

    /** Used when type == TIERED: ordered marginal brackets. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "incentive_rule_tiers", joinColumns = @JoinColumn(name = "rule_id"))
    @OrderColumn(name = "tier_order")
    private List<RuleTier> tiers = new ArrayList<>();

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected IncentiveRule() {
        // JPA
    }

    public static IncentiveRule flat(String name, AppliesTo appliesTo, BigDecimal flatAmount, LocalDate effectiveFrom) {
        IncentiveRule rule = new IncentiveRule();
        rule.name = name;
        rule.type = RuleType.FLAT;
        rule.appliesTo = appliesTo;
        rule.flatAmount = flatAmount;
        rule.effectiveFrom = effectiveFrom;
        return rule;
    }

    public static IncentiveRule percentage(String name, AppliesTo appliesTo, BigDecimal percentage, LocalDate effectiveFrom) {
        IncentiveRule rule = new IncentiveRule();
        rule.name = name;
        rule.type = RuleType.PERCENTAGE;
        rule.appliesTo = appliesTo;
        rule.percentage = percentage;
        rule.effectiveFrom = effectiveFrom;
        return rule;
    }

    public static IncentiveRule tiered(String name, AppliesTo appliesTo, List<RuleTier> tiers, LocalDate effectiveFrom) {
        IncentiveRule rule = new IncentiveRule();
        rule.name = name;
        rule.type = RuleType.TIERED;
        rule.appliesTo = appliesTo;
        rule.tiers = new ArrayList<>(tiers);
        rule.effectiveFrom = effectiveFrom;
        return rule;
    }

    public boolean isEffectiveOn(LocalDate date) {
        if (date.isBefore(effectiveFrom)) {
            return false;
        }
        return effectiveTo == null || !date.isAfter(effectiveTo);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RuleType getType() {
        return type;
    }

    public AppliesTo getAppliesTo() {
        return appliesTo;
    }

    public BigDecimal getFlatAmount() {
        return flatAmount;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }

    public List<RuleTier> getTiers() {
        return tiers;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public LocalDate getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(LocalDate effectiveTo) {
        this.effectiveTo = effectiveTo;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
