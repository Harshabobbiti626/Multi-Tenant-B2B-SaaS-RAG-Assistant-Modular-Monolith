package com.enterprise.saas.security;

import com.enterprise.saas.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;
    private final String testSecret = "0123456789012345678901234567890123456789012345678901234567890123";

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(testSecret, 3600000L);
    }

    @Test
    @DisplayName("Should generate valid JWT token with user and tenant claims")
    void shouldGenerateAndValidateToken() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        String email = "admin@acme.corp";
        String role = "ROLE_ADMIN";

        String token = tokenProvider.generateToken(userId, tenantId, email, role);

        assertThat(token).isNotBlank();
        assertThat(tokenProvider.validateToken(token)).isTrue();
        assertThat(tokenProvider.getUserIdFromToken(token)).isEqualTo(userId);
        assertThat(tokenProvider.getTenantIdFromToken(token)).isEqualTo(tenantId);
        assertThat(tokenProvider.getEmailFromToken(token)).isEqualTo(email);
        assertThat(tokenProvider.getRoleFromToken(token)).isEqualTo(role);
    }

    @Test
    @DisplayName("Should reject tampered or invalid token")
    void shouldRejectInvalidToken() {
        assertThat(tokenProvider.validateToken("invalid.token.payload")).isFalse();
    }
}

