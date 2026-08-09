package com.incentivepay.api.service;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import com.incentivepay.api.messaging.DisbursementCompletedEvent;
import com.incentivepay.api.messaging.DisbursementEventPublisher;
import com.incentivepay.api.repository.DisbursementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Orchestrates the approve/reject/process leg of the disbursement lifecycle
 * (Section 6.3-6.4 of the PRD). Auto-approved disbursements and manually
 * approved ones both funnel through {@link #process(Disbursement)} once they
 * reach APPROVED, so there's exactly one path to DISBURSED.
 */
@Service
public class DisbursementProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DisbursementProcessingService.class);

    private final DisbursementRepository disbursementRepository;
    private final DisbursementStateMachine stateMachine;
    private final PaymentRailClient paymentRailClient;
    private final DisbursementEventPublisher eventPublisher;

    public DisbursementProcessingService(DisbursementRepository disbursementRepository,
                                          DisbursementStateMachine stateMachine,
                                          PaymentRailClient paymentRailClient,
                                          DisbursementEventPublisher eventPublisher) {
        this.disbursementRepository = disbursementRepository;
        this.stateMachine = stateMachine;
        this.paymentRailClient = paymentRailClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Disbursement approve(UUID disbursementId, String approvedBy) {
        Disbursement disbursement = load(disbursementId);
        stateMachine.transition(disbursement, DisbursementStatus.APPROVED);
        disbursement.setApprovedBy(approvedBy);
        disbursement.setApprovedAt(Instant.now());
        disbursement = disbursementRepository.save(disbursement);
        return process(disbursement);
    }

    @Transactional
    public Disbursement reject(UUID disbursementId, String rejectedBy, String reason) {
        Disbursement disbursement = load(disbursementId);
        stateMachine.transition(disbursement, DisbursementStatus.REJECTED);
        disbursement.setApprovedBy(rejectedBy);
        disbursement.setRejectionReason(reason);
        return disbursementRepository.save(disbursement);
    }

    @Transactional
    public Disbursement process(Disbursement disbursement) {
        try {
            PaymentRailClient.PaymentRailResult result = paymentRailClient.submit(disbursement);
            stateMachine.transition(disbursement, DisbursementStatus.DISBURSED);
            disbursement = disbursementRepository.save(disbursement);

            eventPublisher.publishCompleted(new DisbursementCompletedEvent(
                    disbursement.getId(),
                    disbursement.getIncentiveEvent().getParticipant().getExternalRef(),
                    disbursement.getComputedAmount(),
                    "USD",
                    Instant.now(),
                    result.confirmationId()
            ));
            return disbursement;
        } catch (Exception e) {
            log.error("Payment rail processing failed for disbursement {}", disbursement.getId(), e);
            stateMachine.transition(disbursement, DisbursementStatus.FAILED);
            return disbursementRepository.save(disbursement);
        }
    }

    private Disbursement load(UUID disbursementId) {
        return disbursementRepository.findById(disbursementId)
                .orElseThrow(() -> new DisbursementNotFoundException(disbursementId));
    }
}
