package com.incentivepay.api.repository;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DisbursementRepository extends JpaRepository<Disbursement, UUID> {

    List<Disbursement> findByStatus(DisbursementStatus status);

    Optional<Disbursement> findByIncentiveEventId(UUID incentiveEventId);

    @Query("select d from Disbursement d where d.incentiveEvent.participant.id = :participantId")
    List<Disbursement> findByParticipantId(UUID participantId);
}
