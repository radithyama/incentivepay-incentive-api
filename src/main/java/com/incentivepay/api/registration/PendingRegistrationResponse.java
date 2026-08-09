package com.incentivepay.api.registration;

import java.util.List;
import java.util.Map;

public record PendingRegistrationResponse(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        String requestedRole,
        Long createdTimestamp
) {
    @SuppressWarnings("unchecked")
    public static PendingRegistrationResponse from(Map<String, Object> keycloakUser) {
        Map<String, Object> attributes = (Map<String, Object>) keycloakUser.getOrDefault("attributes", Map.of());
        String requestedRole = firstOrNull((List<String>) attributes.get("requestedRole"));

        return new PendingRegistrationResponse(
                (String) keycloakUser.get("id"),
                (String) keycloakUser.get("username"),
                (String) keycloakUser.get("email"),
                (String) keycloakUser.get("firstName"),
                (String) keycloakUser.get("lastName"),
                requestedRole,
                (Long) keycloakUser.get("createdTimestamp")
        );
    }

    private static String firstOrNull(List<String> values) {
        return (values == null || values.isEmpty()) ? null : values.get(0);
    }
}
