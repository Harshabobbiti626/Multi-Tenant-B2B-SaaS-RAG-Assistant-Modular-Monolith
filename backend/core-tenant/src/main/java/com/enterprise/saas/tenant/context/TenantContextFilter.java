package com.enterprise.saas.tenant.context;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filter that captures X-Tenant-ID header (or pre-resolved request attributes)
 * and populates the TenantContext for the lifecycle of the request.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantContextFilter extends OncePerRequestFilter {

    public static final String TENANT_HEADER = "X-Tenant-ID";
    public static final String TENANT_ATTRIBUTE = "resolved_tenant_id";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        try {
            // First check request attributes (e.g. set by JWT authentication filter)
            Object attrTenant = request.getAttribute(TENANT_ATTRIBUTE);
            if (attrTenant instanceof UUID uuid) {
                TenantContext.setTenantId(uuid);
            } else {
                // Fallback to explicit header if present
                String headerTenant = request.getHeader(TENANT_HEADER);
                if (StringUtils.hasText(headerTenant)) {
                    try {
                        TenantContext.setTenantId(UUID.fromString(headerTenant.trim()));
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid UUID passed in X-Tenant-ID: {}", headerTenant);
                    }
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}

