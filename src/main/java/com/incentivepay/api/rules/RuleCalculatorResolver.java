package com.incentivepay.api.rules;

import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RuleCalculatorResolver {

    private final Map<RuleType, RuleCalculationStrategy> strategiesByType;

    public RuleCalculatorResolver(List<RuleCalculationStrategy> strategies) {
        this.strategiesByType = strategies.stream()
                .collect(Collectors.toMap(RuleCalculationStrategy::supports, Function.identity()));
    }

    public BigDecimal calculate(IncentiveRule rule, BigDecimal eventAmount) {
        RuleCalculationStrategy strategy = strategiesByType.get(rule.getType());
        if (strategy == null) {
            throw new RuleCalculationException("No calculation strategy registered for rule type " + rule.getType());
        }
        return strategy.calculate(rule, eventAmount);
    }
}
