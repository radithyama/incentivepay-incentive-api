package com.incentivepay.api.repository;

import com.incentivepay.api.domain.IncentiveEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface IncentiveEventRepository extends JpaRepository<IncentiveEvent, UUID> {

    Optional<IncentiveEvent> findByExternalEventId(String externalEventId);

    boolean existsByExternalEventId(String externalEventId);
}
