package com.incentivepay.api.service;

import com.incentivepay.api.config.ApprovalProperties;
import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import com.incentivepay.api.domain.IncentiveEvent;
import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.Participant;
import com.incentivepay.api.repository.DisbursementRepository;
import com.incentivepay.api.repository.IncentiveEventRepository;
import com.incentivepay.api.repository.IncentiveRuleRepository;
import com.incentivepay.api.repository.ParticipantRepository;
import com.incentivepay.api.rules.RuleCalculatorResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Turns an {@link IncentiveEvent} into a {@link Disbursement}: runs the rule
 * engine, then routes the result to auto-approved or PENDING_APPROVAL based
 * on {@link ApprovalProperties#getAutoApproveThreshold()}.
 */
@Service
public class IncentiveEventService {

    private static final String SYSTEM_AUTO_APPROVE = "system:auto-approve";

    private final RuleCalculatorResolver ruleCalculatorResolver;
    private final DisbursementRepository disbursementRepository;
    private final ApprovalProperties approvalProperties;
    private final DisbursementProcessingService processingService;
    private final IncentiveEventRepository incentiveEventRepository;
    private final ParticipantRepository participantRepository;
    private final IncentiveRuleRepository incentiveRuleRepository;

    public IncentiveEventService(RuleCalculatorResolver ruleCalculatorResolver,
                                  DisbursementRepository disbursementRepository,
                                  ApprovalProperties approvalProperties,
                                  DisbursementProcessingService processingService,
                                  IncentiveEventRepository incentiveEventRepository,
                                  ParticipantRepository participantRepository,
                                  IncentiveRuleRepository incentiveRuleRepository) {
        this.ruleCalculatorResolver = ruleCalculatorResolver;
        this.disbursementRepository = disbursementRepository;
        this.approvalProperties = approvalProperties;
        this.processingService = processingService;
        this.incentiveEventRepository = incentiveEventRepository;
        this.participantRepository = participantRepository;
        this.incentiveRuleRepository = incentiveRuleRepository;
    }

    /**
     * Idempotent entry point used by both manual event submission and the
     * Spring Batch bulk-import job: a repeat call with the same externalEventId
     * returns the existing disbursement instead of creating a duplicate.
     */
    @Transactional
    public Disbursement submitEvent(String externalEventId, String participantExternalRef, UUID ruleId,
                                     String eventType, BigDecimal amount, Instant occurredAt, Long batchJobExecutionId) {
        var existing = incentiveEventRepository.findByExternalEventId(externalEventId);
        if (existing.isPresent()) {
            return disbursementRepository.findByIncentiveEventId(existing.get().getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "IncentiveEvent " + externalEventId + " exists without a disbursement - data integrity issue"));
        }

        Participant participant = participantRepository.findByExternalRef(participantExternalRef)
                .orElseThrow(() -> new ParticipantNotFoundException(participantExternalRef));
        IncentiveRule rule = incentiveRuleRepository.findById(ruleId)
                .orElseThrow(() -> new IncentiveRuleNotFoundException(ruleId));

        IncentiveEvent event = new IncentiveEvent(externalEventId, participant, rule, eventType, amount, occurredAt, batchJobExecutionId);
        event = incentiveEventRepository.save(event);
        return evaluate(event);
    }

    @Transactional
    public Disbursement evaluate(IncentiveEvent event) {
        var rule = event.getRule();
        var participant = event.getParticipant();

        if (!rule.getAppliesTo().matches(participant.getType())) {
            throw new RuleNotApplicableException(
                    "Rule '" + rule.getName() + "' does not apply to participant type " + participant.getType());
        }
        if (!rule.isEffectiveOn(event.getOccurredAt().atZone(java.time.ZoneOffset.UTC).toLocalDate())) {
            throw new RuleNotApplicableException(
                    "Rule '" + rule.getName() + "' is not effective on " + event.getOccurredAt());
        }

        BigDecimal computedAmount = ruleCalculatorResolver.calculate(rule, event.getAmount());
        DisbursementStatus initialStatus = computedAmount.compareTo(approvalProperties.getAutoApproveThreshold()) <= 0
                ? DisbursementStatus.APPROVED
                : DisbursementStatus.PENDING_APPROVAL;

        Disbursement disbursement = new Disbursement(event, computedAmount, initialStatus);
        if (initialStatus == DisbursementStatus.APPROVED) {
            disbursement.setApprovedBy(SYSTEM_AUTO_APPROVE);
            disbursement.setApprovedAt(Instant.now());
        }
        disbursement = disbursementRepository.save(disbursement);

        if (initialStatus == DisbursementStatus.APPROVED) {
            disbursement = processingService.process(disbursement);
        }
        return disbursement;
    }
}
