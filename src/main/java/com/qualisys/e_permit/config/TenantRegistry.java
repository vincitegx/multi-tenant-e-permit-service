package com.qualisys.e_permit.config;

import java.util.Set;

public final class TenantRegistry {

    public static final Set<String> TENANTS = Set.of("ministry_health", "ministry_education");

    private TenantRegistry() {}

    public static boolean isValid(String tenant) {
        return tenant != null && TENANTS.contains(tenant.toLowerCase(java.util.Locale.ROOT));
    }
}
