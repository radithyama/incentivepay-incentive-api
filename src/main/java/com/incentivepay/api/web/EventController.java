package com.incentivepay.api.web;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.service.IncentiveEventService;
import com.incentivepay.api.web.dto.CreateEventRequest;
import com.incentivepay.api.web.dto.DisbursementResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Single manual event entry - the non-bulk counterpart to the Spring Batch CSV import. */
@RestController
@RequestMapping("/v1/events")
public class EventController {

    private final IncentiveEventService incentiveEventService;

    public EventController(IncentiveEventService incentiveEventService) {
        this.incentiveEventService = incentiveEventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisbursementResponse submit(@Valid @RequestBody CreateEventRequest request) {
        Disbursement disbursement = incentiveEventService.submitEvent(
                request.externalEventId(),
                request.participantExternalRef(),
                request.ruleId(),
                request.eventType(),
                request.amount(),
                request.occurredAt(),
                null
        );
        return DisbursementResponse.from(disbursement);
    }
}
