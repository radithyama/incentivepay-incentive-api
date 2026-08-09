package com.incentivepay.api.security;

/**
 * Keycloak realm roles, as configured in infra/keycloak/realm-export.json.
 * Spring Security authorities carry the ROLE_ prefix; these constants are
 * the bare Keycloak role names used in hasRole(...) checks.
 */
public final class Roles {

    public static final String INCENTIVE_ADMIN = "incentive-admin";
    public static final String APPROVER = "approver";
    public static final String FINANCE_OPS = "finance-ops";
    public static final String VIEWER = "viewer";

    private Roles() {
    }
}
