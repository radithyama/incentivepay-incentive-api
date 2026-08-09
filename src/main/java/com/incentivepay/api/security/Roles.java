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
    /**
     * Split out from incentive-admin: owns account provisioning
     * (/v1/admin/pending-registrations) only, with zero access to rules,
     * participants, or events. incentive-admin conversely has no access to
     * /v1/admin/** - the person who shapes payout rules shouldn't also be
     * the one granting system access, and vice versa.
     */
    public static final String USER_ADMIN = "user-admin";

    public static final Set<String> ALL = Set.of(INCENTIVE_ADMIN, APPROVER, FINANCE_OPS, VIEWER, USER_ADMIN);

    private Roles() {
    }
}
