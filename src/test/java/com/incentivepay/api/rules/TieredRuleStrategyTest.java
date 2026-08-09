package com.incentivepay.api.rules;

import com.incentivepay.api.domain.AppliesTo;
import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleTier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tiers: [0,1000) @ 2%, [1000,5000) @ 5%, [5000,∞) @ 8% - marginal, like a tax bracket.
 * These boundary cases are exactly what an AI-generated first draft got wrong by
 * looking up a single bracket instead of summing marginal slices; see AI_USAGE.md.
 */
class TieredRuleStrategyTest {

    private final TieredRuleStrategy strategy = new TieredRuleStrategy();

    private IncentiveRule threeTierRule() {
        List<RuleTier> tiers = List.of(
                new RuleTier(new BigDecimal("0"), new BigDecimal("1000"), new BigDecimal("0.02")),
                new RuleTier(new BigDecimal("1000"), new BigDecimal("5000"), new BigDecimal("0.05")),
                new RuleTier(new BigDecimal("5000"), null, new BigDecimal("0.08"))
        );
        return IncentiveRule.tiered("Quarterly sales tiers", AppliesTo.PARTNER, tiers, LocalDate.of(2026, 1, 1));
    }

    @Test
    void amountWithinFirstTierOnlyUsesFirstRate() {
        BigDecimal result = strategy.calculate(threeTierRule(), new BigDecimal("500"));

        assertThat(result).isEqualByComparingTo("10.00"); // 500 * 2%
    }

    @Test
    void amountExactlyAtTierBoundaryStaysInLowerTier() {
        // 1000 is the upper (exclusive) bound of tier 1, so it must NOT spill into tier 2's rate.
        BigDecimal result = strategy.calculate(threeTierRule(), new BigDecimal("1000"));

        assertThat(result).isEqualByComparingTo("20.00"); // 1000 * 2%, tier 2 does not apply
    }

    @Test
    void amountJustOverBoundaryOnlyTaxesTheMarginalSlice() {
        BigDecimal result = strategy.calculate(threeTierRule(), new BigDecimal("1500"));

        // First 1000 @ 2% = 20.00, next 500 @ 5% = 25.00
        assertThat(result).isEqualByComparingTo("45.00");
    }

    @Test
    void amountSpanningAllTiersSumsEachMarginalSlice() {
        BigDecimal result = strategy.calculate(threeTierRule(), new BigDecimal("6000"));

        // 1000 @ 2% = 20.00, next 4000 @ 5% = 200.00, next 1000 @ 8% = 80.00
        assertThat(result).isEqualByComparingTo("300.00");
    }

    @Test
    void zeroAmountProducesZero() {
        BigDecimal result = strategy.calculate(threeTierRule(), BigDecimal.ZERO);

        assertThat(result).isEqualByComparingTo("0.00");
    }
}
