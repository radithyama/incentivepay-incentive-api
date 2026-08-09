package com.incentivepay.api.service;

import java.util.UUID;

public class IncentiveRuleNotFoundException extends RuntimeException {

    public IncentiveRuleNotFoundException(UUID id) {
        super("Incentive rule not found: " + id);
    }
}
