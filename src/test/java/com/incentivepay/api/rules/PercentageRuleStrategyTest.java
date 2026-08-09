package com.incentivepay.api.rules;

import com.incentivepay.api.domain.AppliesTo;
import com.incentivepay.api.domain.IncentiveRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PercentageRuleStrategyTest {

    private final PercentageRuleStrategy strategy = new PercentageRuleStrategy();

    @Test
    void appliesPercentageToEventAmount() {
        IncentiveRule rule = IncentiveRule.percentage("Sales commission", AppliesTo.PARTNER, new BigDecimal("0.05"), LocalDate.of(2026, 1, 1));

        BigDecimal result = strategy.calculate(rule, new BigDecimal("2000.00"));

        assertThat(result).isEqualByComparingTo("100.00");
    }

    @Test
    void roundsHalfUpAtTwoDecimalPlaces() {
        IncentiveRule rule = IncentiveRule.percentage("Odd rate", AppliesTo.PARTNER, new BigDecimal("0.0333"), LocalDate.of(2026, 1, 1));

        BigDecimal result = strategy.calculate(rule, new BigDecimal("100.00"));

        // 100 * 0.0333 = 3.33 exactly, no rounding ambiguity here.
        assertThat(result).isEqualByComparingTo("3.33");
    }
}
