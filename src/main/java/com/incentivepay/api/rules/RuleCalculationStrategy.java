package com.incentivepay.api.rules;

import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleType;

import java.math.BigDecimal;

/**
 * One calculation algorithm per {@link RuleType}. Adding a new rule type
 * means adding a new implementation, not touching existing ones.
 */
public interface RuleCalculationStrategy {

    RuleType supports();

    /**
     * @param rule       the rule to apply; guaranteed to be of type {@link #supports()}
     * @param eventAmount the IncentiveEvent's amount/saleValue the rule is evaluated against
     * @return the computed disbursement amount, scale 2, HALF_UP
     */
    BigDecimal calculate(IncentiveRule rule, BigDecimal eventAmount);
}
