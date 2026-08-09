package com.incentivepay.api.rules;

import com.incentivepay.api.domain.AppliesTo;
import com.incentivepay.api.domain.IncentiveRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlatRuleStrategyTest {

    private final FlatRuleStrategy strategy = new FlatRuleStrategy();

    @Test
    void returnsTheConfiguredFlatAmountRegardlessOfEventAmount() {
        IncentiveRule rule = IncentiveRule.flat("Referral bonus", AppliesTo.BOTH, new BigDecimal("150"), LocalDate.of(2026, 1, 1));

        BigDecimal result = strategy.calculate(rule, new BigDecimal("999999.99"));

        assertThat(result).isEqualByComparingTo("150.00");
    }

    @Test
    void scalesToTwoDecimalPlaces() {
        IncentiveRule rule = IncentiveRule.flat("Rounded", AppliesTo.BOTH, new BigDecimal("100.005"), LocalDate.of(2026, 1, 1));

        BigDecimal result = strategy.calculate(rule, BigDecimal.ZERO);

        assertThat(result).isEqualByComparingTo("100.01");
    }

    @Test
    void rejectsRuleWithoutFlatAmount() {
        IncentiveRule rule = IncentiveRule.percentage("Not flat", AppliesTo.BOTH, new BigDecimal("0.05"), LocalDate.of(2026, 1, 1));

        assertThatThrownBy(() -> strategy.calculate(rule, BigDecimal.TEN))
                .isInstanceOf(RuleCalculationException.class);
    }
}
