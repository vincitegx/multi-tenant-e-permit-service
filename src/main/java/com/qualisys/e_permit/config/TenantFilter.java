package com.qualisys.e_permit.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TenantFilter.class);
    private static final String MDC_TENANT_KEY = "tenant";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String tenantId = request.getHeader("X-Tenant-ID");

        if (tenantId == null || tenantId.isBlank()) {
            log.warn("Rejected request to {} — missing X-Tenant-ID header", request.getRequestURI());
            response.setStatus(400);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"X-Tenant-ID header is required\"}");
            return;
        }

        if (!TenantRegistry.isValid(tenantId)) {
            log.warn("Rejected request to {} — unknown tenant '{}'", request.getRequestURI(), tenantId);
            response.setStatus(400);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Unknown tenant: " + tenantId + "\"}");
            return;
        }

        TenantContext.setCurrentTenant(tenantId);
        MDC.put(MDC_TENANT_KEY, tenantId);
        log.debug("Tenant context set to '{}' for {} {}", tenantId, request.getMethod(), request.getRequestURI());
        try {
            filterChain.doFilter(request, response);
        } finally {
            log.debug("Clearing tenant context for '{}'", TenantContext.getCurrentTenant());
            TenantContext.clear();
            MDC.remove(MDC_TENANT_KEY);
        }
    }
}
