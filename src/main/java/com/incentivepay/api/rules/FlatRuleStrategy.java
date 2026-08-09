package com.incentivepay.api.rules;

import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class FlatRuleStrategy implements RuleCalculationStrategy {

    @Override
    public RuleType supports() {
        return RuleType.FLAT;
    }

    @Override
    public BigDecimal calculate(IncentiveRule rule, BigDecimal eventAmount) {
        BigDecimal flatAmount = rule.getFlatAmount();
        if (flatAmount == null) {
            throw new RuleCalculationException("FLAT rule '" + rule.getName() + "' has no flatAmount configured");
        }
        return flatAmount.setScale(2, RoundingMode.HALF_UP);
    }
}
