package com.incentivepay.api.registration;

import com.incentivepay.api.security.KeycloakAdminProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Thin wrapper over the parts of Keycloak's Admin REST API the registration
 * flow needs: create a disabled user pending approval, list pending users,
 * approve (enable + assign a role), reject (delete). Authenticates as the
 * {@code incentivepay-admin-service} service account client, which holds the
 * realm-management "manage-users" client role - nothing broader.
 */
@Component
public class KeycloakAdminClient {

    private final RestClient restClient;
    private final KeycloakAdminProperties properties;

    public KeycloakAdminClient(KeycloakAdminProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.builder().baseUrl(properties.getBaseUrl()).build();
    }

    public void createPendingUser(String username, String email, String displayName, String password, String requestedRole) {
        String[] names = splitDisplayName(displayName);
        Map<String, Object> body = Map.of(
                "username", username,
                "email", email,
                "firstName", names[0],
                "lastName", names[1],
                "enabled", false,
                "emailVerified", false,
                "attributes", Map.of("requestedRole", List.of(requestedRole)),
                "credentials", List.of(Map.of("type", "password", "value", password, "temporary", false))
        );

        try {
            restClient.post()
                    .uri("/admin/realms/{realm}/users", properties.getRealm())
                    .header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new UsernameOrEmailTakenException(username);
            }
            throw e;
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listPendingUsers() {
        // briefRepresentation=false: the list endpoint omits "attributes" (where
        // requestedRole lives) by default - without this every pending user
        // looks like it requested nothing.
        List<Map<String, Object>> users = restClient.get()
                .uri("/admin/realms/{realm}/users?enabled=false&max=200&briefRepresentation=false", properties.getRealm())
                .header("Authorization", bearer())
                .retrieve()
                .body(List.class);
        return users == null ? List.of() : users;
    }

    @SuppressWarnings("unchecked")
    public void approveUser(String userId, String role) {
        String token = bearer();

        Map<String, Object> user = new HashMap<>(restClient.get()
                .uri("/admin/realms/{realm}/users/{id}", properties.getRealm(), userId)
                .header("Authorization", token)
                .retrieve()
                .body(Map.class));
        user.put("enabled", true);

        restClient.put()
                .uri("/admin/realms/{realm}/users/{id}", properties.getRealm(), userId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(user)
                .retrieve()
                .toBodilessEntity();

        Map<String, Object> roleRepresentation = restClient.get()
                .uri("/admin/realms/{realm}/roles/{role}", properties.getRealm(), role)
                .header("Authorization", token)
                .retrieve()
                .body(Map.class);

        restClient.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.getRealm(), userId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(roleRepresentation))
                .retrieve()
                .toBodilessEntity();
    }

    public void rejectUser(String userId) {
        restClient.delete()
                .uri("/admin/realms/{realm}/users/{id}", properties.getRealm(), userId)
                .header("Authorization", bearer())
                .retrieve()
                .toBodilessEntity();
    }

    private String bearer() {
        return "Bearer " + fetchServiceAccountToken();
    }

    @SuppressWarnings("unchecked")
    private String fetchServiceAccountToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.getClientId());
        form.add("client_secret", properties.getClientSecret());

        Map<String, Object> response = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", properties.getRealm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        return (String) response.get("access_token");
    }

    private String[] splitDisplayName(String displayName) {
        String trimmed = displayName.trim();
        int spaceIndex = trimmed.indexOf(' ');
        if (spaceIndex < 0) {
            return new String[]{trimmed, "-"};
        }
        List<String> parts = new ArrayList<>(List.of(trimmed.split(" ", 2)));
        return new String[]{parts.get(0), parts.get(1)};
    }
}
