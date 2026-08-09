package com.incentivepay.api.web;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import com.incentivepay.api.repository.DisbursementRepository;
import com.incentivepay.api.service.DisbursementNotFoundException;
import com.incentivepay.api.service.DisbursementProcessingService;
import com.incentivepay.api.web.dto.DisbursementResponse;
import com.incentivepay.api.web.dto.RejectRequest;
import jakarta.validation.Valid;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/v1/disbursements")
public class DisbursementController {

    private final DisbursementRepository disbursementRepository;
    private final DisbursementProcessingService processingService;

    public DisbursementController(DisbursementRepository disbursementRepository,
                                   DisbursementProcessingService processingService) {
        this.disbursementRepository = disbursementRepository;
        this.processingService = processingService;
    }

    // Read-only transaction keeps the Hibernate session open through the DTO
    // mapping below - findAll()/findById() otherwise return outside any
    // session (each Spring Data call has its own short-lived transaction),
    // so accessing the lazy incentiveEvent/participant association while
    // building the response threw LazyInitializationException for any
    // disbursement whose associations hadn't already been initialized
    // elsewhere in the same request (e.g. during approve()'s payment/event
    // publishing step).
    @GetMapping
    @Transactional(readOnly = true)
    public List<DisbursementResponse> list(@RequestParam(required = false) DisbursementStatus status) {
        List<Disbursement> disbursements = status != null
                ? disbursementRepository.findByStatus(status)
                : disbursementRepository.findAll();
        return disbursements.stream().map(DisbursementResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public DisbursementResponse get(@PathVariable UUID id) {
        return disbursementRepository.findById(id)
                .map(DisbursementResponse::from)
                .orElseThrow(() -> new DisbursementNotFoundException(id));
    }

    // @Transactional here (propagation REQUIRED, the default) makes this
    // method and processingService's own @Transactional call share one
    // session, so the DTO mapping below - which walks the lazy
    // incentiveEvent/participant association - runs before that session
    // closes. See the comment on list() above for the failure mode this
    // avoids.
    @PostMapping("/{id}/approve")
    @Transactional
    public DisbursementResponse approve(@PathVariable UUID id, JwtAuthenticationToken auth) {
        Disbursement approved = processingService.approve(id, usernameOf(auth));
        return DisbursementResponse.from(approved);
    }

    @PostMapping("/{id}/reject")
    @Transactional
    public DisbursementResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectRequest request,
                                        JwtAuthenticationToken auth) {
        Disbursement rejected = processingService.reject(id, usernameOf(auth), request.reason());
        return DisbursementResponse.from(rejected);
    }

    private String usernameOf(JwtAuthenticationToken auth) {
        Jwt jwt = auth.getToken();
        return Optional.ofNullable(jwt.getClaimAsString("preferred_username")).orElse(jwt.getSubject());
    }
}
