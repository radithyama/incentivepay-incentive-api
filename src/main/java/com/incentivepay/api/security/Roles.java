package com.incentivepay.api.security;

import java.util.Set;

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

    public static final Set<String> ALL = Set.of(INCENTIVE_ADMIN, APPROVER, FINANCE_OPS, VIEWER);

    private Roles() {
    }
}
