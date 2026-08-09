package com.incentivepay.api.rules;

import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleTier;
import com.incentivepay.api.domain.RuleType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Marginal (tax-bracket-style) tiered calculation: each tier's rate applies
 * only to the slice of eventAmount that falls inside [minAmount, maxAmount),
 * not to the whole amount once a threshold is crossed. This is the
 * boundary-value case that's easy to get wrong — see AI_USAGE.md for the
 * specific mistake an AI-generated first draft made here.
 */
@Component
public class TieredRuleStrategy implements RuleCalculationStrategy {

    @Override
    public RuleType supports() {
        return RuleType.TIERED;
    }

    @Override
    public BigDecimal calculate(IncentiveRule rule, BigDecimal eventAmount) {
        List<RuleTier> tiers = rule.getTiers();
        if (tiers == null || tiers.isEmpty()) {
            throw new RuleCalculationException("TIERED rule '" + rule.getName() + "' has no tiers configured");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (RuleTier tier : tiers) {
            BigDecimal tierMin = tier.getMinAmount();
            BigDecimal tierMax = tier.getMaxAmount(); // null == unbounded

            if (eventAmount.compareTo(tierMin) <= 0) {
                // Event doesn't reach this bracket at all.
                continue;
            }

            BigDecimal sliceTop = (tierMax == null) ? eventAmount : eventAmount.min(tierMax);
            BigDecimal sliceAmount = sliceTop.subtract(tierMin);
            if (sliceAmount.signum() <= 0) {
                continue;
            }

            total = total.add(sliceAmount.multiply(tier.getRate()));
        }

        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
