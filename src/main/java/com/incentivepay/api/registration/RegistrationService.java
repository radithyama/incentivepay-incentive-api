package com.incentivepay.api.registration;

import com.incentivepay.api.security.Roles;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

import java.util.Comparator;
import java.util.List;

/**
 * Self-registration with mandatory admin approval (PRD follow-up: "registration
 * feature that would be approved by the admin"). New users land in Keycloak
 * disabled and role-less; only {@link #approve} makes them usable. There is no
 * database table for this - Keycloak (enabled=false + a "requestedRole"
 * attribute) is the only source of truth, so there's one place state can drift.
 */
@Service
public class RegistrationService {

    private final KeycloakAdminClient keycloakAdminClient;

    public RegistrationService(KeycloakAdminClient keycloakAdminClient) {
        this.keycloakAdminClient = keycloakAdminClient;
    }

    public void register(RegisterRequest request) {
        String requestedRole = request.requestedRole();
        if (!Roles.ALL.contains(requestedRole)) {
            throw new IllegalArgumentException("Unknown role: " + requestedRole);
        }
        keycloakAdminClient.createPendingUser(
                request.username(), request.email(), request.displayName(), request.password(), requestedRole);
    }

    public List<PendingRegistrationResponse> listPending() {
        return keycloakAdminClient.listPendingUsers().stream()
                .map(PendingRegistrationResponse::from)
                .sorted(Comparator.comparing(PendingRegistrationResponse::createdTimestamp,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public void approve(String userId, String role) {
        if (!Roles.ALL.contains(role)) {
            throw new IllegalArgumentException("Unknown role: " + role);
        }
        try {
            keycloakAdminClient.approveUser(userId, role);
        } catch (RestClientResponseException e) {
            throw translateNotFound(userId, e);
        }
    }

    public void reject(String userId) {
        try {
            keycloakAdminClient.rejectUser(userId);
        } catch (RestClientResponseException e) {
            throw translateNotFound(userId, e);
        }
    }

    private RuntimeException translateNotFound(String userId, RestClientResponseException e) {
        if (e.getStatusCode().value() == 404) {
            return new PendingRegistrationNotFoundException(userId);
        }
        return e;
    }
}
