package com.vladmihalcea.hpjp.spring.multitenancy.util;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;

/**
 * Holds the current tenant identifier, which, in a web application,
 * would be set by a Servlet filter or a Spring Security component
 * based on the currently authenticated user.
 *
 * @author Vlad Mihalcea
 */
public class TenantContext {

    /**
     * The root tenant can see the data of all tenants,
     * and it's meant to be used only by maintenance tasks.
     */
    public static final String ROOT_TENANT = "root";

    /**
     * Hibernate requires a tenant identifier for every Session,
     * including the ones Spring Data opens when validating the
     * {@code @Query} methods at bootstrap time. The unknown tenant owns no data,
     * so a thread that did not set its tenant cannot see the data of other tenants.
     */
    public static final String UNKNOWN_TENANT = "unknown";

    private static final ThreadLocal<String> TENANT_IDENTIFIER = new ThreadLocal<>();

    public static void setTenant(String tenantIdentifier) {
        TENANT_IDENTIFIER.set(tenantIdentifier);
    }

    public static String getTenant() {
        return TENANT_IDENTIFIER.get();
    }

    public static void reset() {
        TENANT_IDENTIFIER.remove();
    }

    /**
     * Hibernate calls this resolver every time it opens a new Session,
     * which, in Spring, happens when the transaction is started.
     */
    public static class TenantIdentifierResolver implements CurrentTenantIdentifierResolver<String> {

        @Override
        public String resolveCurrentTenantIdentifier() {
            String tenantId = TENANT_IDENTIFIER.get();
            return tenantId != null ? tenantId : UNKNOWN_TENANT;
        }

        @Override
        public boolean validateExistingCurrentSessions() {
            return false;
        }

        /**
         * When the current tenant is the root one,
         * Hibernate no longer filters the entities by the tenant identifier.
         */
        @Override
        public boolean isRoot(String tenantId) {
            return ROOT_TENANT.equals(tenantId);
        }
    }
}
