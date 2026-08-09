package com.incentivepay.api.rules;

import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class PercentageRuleStrategy implements RuleCalculationStrategy {

    @Override
    public RuleType supports() {
        return RuleType.PERCENTAGE;
    }

    @Override
    public BigDecimal calculate(IncentiveRule rule, BigDecimal eventAmount) {
        BigDecimal percentage = rule.getPercentage();
        if (percentage == null) {
            throw new RuleCalculationException("PERCENTAGE rule '" + rule.getName() + "' has no percentage configured");
        }
        return eventAmount.multiply(percentage).setScale(2, RoundingMode.HALF_UP);
    }
}
