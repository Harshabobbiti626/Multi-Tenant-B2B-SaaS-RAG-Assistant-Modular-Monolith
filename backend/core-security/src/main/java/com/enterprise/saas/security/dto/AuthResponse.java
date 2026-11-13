package com.enterprise.saas.security.dto;

import com.enterprise.saas.security.model.UserRole;
import java.util.UUID;

public record AuthResponse(
        String token,
        UUID userId,
        UUID tenantId,
        String email,
        String firstName,
        String lastName,
        UserRole role) {
}
