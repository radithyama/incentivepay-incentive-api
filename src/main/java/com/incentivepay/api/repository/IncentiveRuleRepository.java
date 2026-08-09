package com.incentivepay.api.repository;

import com.incentivepay.api.domain.IncentiveRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface IncentiveRuleRepository extends JpaRepository<IncentiveRule, UUID> {
}
