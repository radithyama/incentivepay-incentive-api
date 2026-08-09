package com.incentivepay.api.repository;

import com.incentivepay.api.domain.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ParticipantRepository extends JpaRepository<Participant, UUID> {

    Optional<Participant> findByExternalRef(String externalRef);
}
