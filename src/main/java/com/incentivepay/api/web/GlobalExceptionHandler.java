package com.incentivepay.api.web;

import com.incentivepay.api.registration.PendingRegistrationNotFoundException;
import com.incentivepay.api.registration.UsernameOrEmailTakenException;
import com.incentivepay.api.rules.RuleCalculationException;
import com.incentivepay.api.service.DisbursementNotFoundException;
import com.incentivepay.api.service.IllegalStateTransitionException;
import com.incentivepay.api.service.IncentiveRuleNotFoundException;
import com.incentivepay.api.service.ParticipantNotFoundException;
import com.incentivepay.api.service.RuleNotApplicableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({DisbursementNotFoundException.class, ParticipantNotFoundException.class,
            IncentiveRuleNotFoundException.class, PendingRegistrationNotFoundException.class})
    public ResponseEntity<Object> handleNotFound(RuntimeException e) {
        return body(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({IllegalStateTransitionException.class, UsernameOrEmailTakenException.class})
    public ResponseEntity<Object> handleConflict(RuntimeException e) {
        return body(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler({RuleNotApplicableException.class, RuleCalculationException.class})
    public ResponseEntity<Object> handleUnprocessable(RuntimeException e) {
        return body(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleBadRequest(IllegalArgumentException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    private ResponseEntity<Object> body(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "message", message
        ));
    }
}
