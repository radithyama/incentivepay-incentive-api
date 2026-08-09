package com.incentivepay.api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "incentivepay.keycloak-admin")
public class KeycloakAdminProperties {

    /** Base URL Keycloak is reachable at from this container - internal Docker network address, not the public domain. */
    private String baseUrl = "http://localhost:8081";

    private String realm = "incentivepay";

    /** Confidential client with serviceAccountsEnabled + the realm-management "manage-users" client role. */
    private String clientId = "incentivepay-admin-service";

    private String clientSecret;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getRealm() {
        return realm;
    }

    public void setRealm(String realm) {
        this.realm = realm;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }
}
