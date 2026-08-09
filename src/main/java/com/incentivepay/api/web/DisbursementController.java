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

    @GetMapping
    public List<DisbursementResponse> list(@RequestParam(required = false) DisbursementStatus status) {
        List<Disbursement> disbursements = status != null
                ? disbursementRepository.findByStatus(status)
                : disbursementRepository.findAll();
        return disbursements.stream().map(DisbursementResponse::from).toList();
    }

    @GetMapping("/{id}")
    public DisbursementResponse get(@PathVariable UUID id) {
        return disbursementRepository.findById(id)
                .map(DisbursementResponse::from)
                .orElseThrow(() -> new DisbursementNotFoundException(id));
    }

    @PostMapping("/{id}/approve")
    public DisbursementResponse approve(@PathVariable UUID id, JwtAuthenticationToken auth) {
        Disbursement approved = processingService.approve(id, usernameOf(auth));
        return DisbursementResponse.from(approved);
    }

    @PostMapping("/{id}/reject")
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
