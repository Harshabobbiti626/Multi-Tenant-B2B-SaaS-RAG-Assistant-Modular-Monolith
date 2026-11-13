package com.enterprise.saas.controller;

import com.enterprise.saas.tenant.context.TenantContext;
import com.enterprise.saas.tenant.dto.CreateTenantRequest;
import com.enterprise.saas.tenant.dto.TenantDto;
import com.enterprise.saas.tenant.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tenants")
@RequiredArgsConstructor
@Tag(name = "Tenants", description = "Tenant Provisioning and Quota Management")
public class TenantController {

    private final TenantService tenantService;

    @PostMapping("/register")
    @Operation(summary = "Provision a new tenant organization")
    public ResponseEntity<TenantDto> registerTenant(@Valid @RequestBody CreateTenantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.createTenant(request));
    }

    @GetMapping("/current")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current tenant metadata and quota usage")
    public ResponseEntity<TenantDto> getCurrentTenant() {
        UUID tenantId = TenantContext.getRequiredTenantId();
        return ResponseEntity.ok(tenantService.getTenantById(tenantId));
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get tenant public details by slug")
    public ResponseEntity<TenantDto> getTenantBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(tenantService.getTenantBySlug(slug));
    }
}
