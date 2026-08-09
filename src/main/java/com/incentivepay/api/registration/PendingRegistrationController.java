package com.incentivepay.api.registration;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** incentive-admin only - see SecurityConfig. */
@RestController
@RequestMapping("/v1/admin/pending-registrations")
public class PendingRegistrationController {

    private final RegistrationService registrationService;

    public PendingRegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping
    public List<PendingRegistrationResponse> list() {
        return registrationService.listPending();
    }

    @PostMapping("/{id}/approve")
    public void approve(@PathVariable String id, @Valid @RequestBody ApproveRegistrationRequest request) {
        registrationService.approve(id, request.role());
    }

    @DeleteMapping("/{id}")
    public void reject(@PathVariable String id) {
        registrationService.reject(id);
    }
}
