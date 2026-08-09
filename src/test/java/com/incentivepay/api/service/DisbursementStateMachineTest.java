package com.incentivepay.api.service;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import com.incentivepay.api.domain.IncentiveEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DisbursementStateMachineTest {

    private final DisbursementStateMachine stateMachine = new DisbursementStateMachine();

    private Disbursement disbursementIn(DisbursementStatus status) {
        IncentiveEvent event = Mockito.mock(IncentiveEvent.class);
        Disbursement disbursement = new Disbursement(event, new BigDecimal("100.00"), status);
        return disbursement;
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING_APPROVAL, APPROVED",
            "PENDING_APPROVAL, REJECTED",
            "APPROVED, DISBURSED",
            "APPROVED, FAILED",
            "FAILED, DISBURSED",
    })
    void allowsLegalTransitions(DisbursementStatus from, DisbursementStatus to) {
        Disbursement disbursement = disbursementIn(from);

        stateMachine.transition(disbursement, to);

        assertThat(disbursement.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest
    @CsvSource({
            "REJECTED, APPROVED",
            "DISBURSED, PENDING_APPROVAL",
            "PENDING_APPROVAL, DISBURSED",
            "APPROVED, PENDING_APPROVAL",
    })
    void rejectsIllegalTransitions(DisbursementStatus from, DisbursementStatus to) {
        Disbursement disbursement = disbursementIn(from);

        assertThatThrownBy(() -> stateMachine.transition(disbursement, to))
                .isInstanceOf(IllegalStateTransitionException.class);
        assertThat(disbursement.getStatus()).isEqualTo(from);
    }

    @Test
    void canTransitionReflectsSameRulesWithoutMutating() {
        assertThat(stateMachine.canTransition(DisbursementStatus.PENDING_APPROVAL, DisbursementStatus.APPROVED)).isTrue();
        assertThat(stateMachine.canTransition(DisbursementStatus.DISBURSED, DisbursementStatus.APPROVED)).isFalse();
    }
}
