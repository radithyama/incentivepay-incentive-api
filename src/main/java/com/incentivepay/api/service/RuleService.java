package com.incentivepay.api.service;

import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.RuleTier;
import com.incentivepay.api.repository.IncentiveRuleRepository;
import com.incentivepay.api.web.dto.CreateRuleRequest;
import com.incentivepay.api.web.dto.TierDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RuleService {

    private final IncentiveRuleRepository ruleRepository;

    public RuleService(IncentiveRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Transactional
    public IncentiveRule create(CreateRuleRequest request) {
        IncentiveRule rule = switch (request.type()) {
            case FLAT -> {
                requireNonNull(request.flatAmount(), "flatAmount is required for FLAT rules");
                yield IncentiveRule.flat(request.name(), request.appliesTo(), request.flatAmount(), request.effectiveFrom());
            }
            case PERCENTAGE -> {
                requireNonNull(request.percentage(), "percentage is required for PERCENTAGE rules");
                yield IncentiveRule.percentage(request.name(), request.appliesTo(), request.percentage(), request.effectiveFrom());
            }
            case TIERED -> {
                List<TierDto> tierDtos = request.tiers();
                if (tierDtos == null || tierDtos.isEmpty()) {
                    throw new IllegalArgumentException("tiers is required for TIERED rules");
                }
                List<RuleTier> tiers = tierDtos.stream()
                        .map(t -> new RuleTier(t.minAmount(), t.maxAmount(), t.rate()))
                        .toList();
                yield IncentiveRule.tiered(request.name(), request.appliesTo(), tiers, request.effectiveFrom());
            }
        };
        return ruleRepository.save(rule);
    }

    private void requireNonNull(Object value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
    }
}
