package com.enterprise.saas.security;

import com.enterprise.saas.security.dto.AuthRequest;
import com.enterprise.saas.security.dto.AuthResponse;
import com.enterprise.saas.security.jwt.JwtTokenProvider;
import com.enterprise.saas.security.model.User;
import com.enterprise.saas.security.model.UserRole;
import com.enterprise.saas.security.repository.UserRepository;
import com.enterprise.saas.security.service.AuthServiceImpl;
import com.enterprise.saas.tenant.service.TenantService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceUnitTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantService tenantService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    @DisplayName("Should successfully authenticate valid user and return JWT with role claims")
    void shouldLoginValidUser() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String email = "admin@acme.corp";
        String password = "SecretPassword123";

        User mockUser = User.builder()
                .id(userId)
                .tenantId(tenantId)
                .email(email)
                .passwordHash("hashed-password")
                .role(UserRole.ROLE_ADMIN)
                .enabled(true)
                .build();

        when(userRepository.findByTenantIdAndEmail(tenantId, email)).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches(password, "hashed-password")).thenReturn(true);
        when(jwtTokenProvider.generateToken(eq(userId), eq(tenantId), eq(email), eq("ROLE_ADMIN")))
                .thenReturn("mocked.jwt.token");

        AuthResponse response = authService.login(new AuthRequest(tenantId, email, password));

        assertThat(response).isNotNull();
        assertThat(response.token()).isEqualTo("mocked.jwt.token");
        assertThat(response.role()).isEqualTo(UserRole.ROLE_ADMIN);
        assertThat(response.userId()).isEqualTo(userId);
    }
}
