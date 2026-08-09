package com.incentivepay.api.web;

import com.incentivepay.api.registration.PendingRegistrationNotFoundException;
import com.incentivepay.api.registration.UsernameOrEmailTakenException;
import com.incentivepay.api.rules.RuleCalculationException;
import com.incentivepay.api.service.DisbursementNotFoundException;
import com.incentivepay.api.service.IllegalStateTransitionException;
import com.incentivepay.api.service.IncentiveRuleNotFoundException;
import com.incentivepay.api.service.ParticipantNotFoundException;
import com.incentivepay.api.service.RuleNotApplicableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * An unexpected (non-2xx, not otherwise handled) response from Keycloak's
     * Admin API - e.g. the service account's role mapping being missing or
     * revoked. Without this, RestClient's exception fell through to Spring
     * Security's OAuth2 entry point and came back as a misleading 401 on an
     * endpoint that has nothing to do with the caller's own auth.
     */
    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<Object> handleUpstreamFailure(RestClientResponseException e) {
        log.error("Unexpected response from an upstream service: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
        return body(HttpStatus.BAD_GATEWAY, "An upstream service (Keycloak) rejected this request unexpectedly.");
    }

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
