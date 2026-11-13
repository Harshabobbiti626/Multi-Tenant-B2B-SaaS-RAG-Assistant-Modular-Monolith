package com.enterprise.saas.security.service;

import com.enterprise.saas.security.dto.AuthRequest;
import com.enterprise.saas.security.dto.AuthResponse;
import com.enterprise.saas.security.dto.RegisterUserRequest;
import com.enterprise.saas.security.jwt.JwtTokenProvider;
import com.enterprise.saas.security.model.User;
import com.enterprise.saas.security.model.UserRole;
import com.enterprise.saas.security.repository.UserRepository;
import com.enterprise.saas.tenant.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        User user;
        if (request.tenantId() != null) {
            user = userRepository.findByTenantIdAndEmail(request.tenantId(), request.email().toLowerCase().trim())
                    .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        } else {
            user = userRepository.findByEmail(request.email().toLowerCase().trim())
                    .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BadCredentialsException("User account is disabled");
        }

        String token = jwtTokenProvider.generateToken(
                user.getId(),
                user.getTenantId(),
                user.getEmail(),
                user.getRole().name()
        );

        return new AuthResponse(
                token,
                user.getId(),
                user.getTenantId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole()
        );
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterUserRequest request) {
        // Validate tenant existence
        tenantService.getTenantById(request.tenantId());

        String email = request.email().toLowerCase().trim();
        if (userRepository.existsByTenantIdAndEmail(request.tenantId(), email)) {
            throw new IllegalArgumentException("User with email '" + email + "' already exists for this tenant");
        }

        UserRole role = request.role() != null ? request.role() : UserRole.ROLE_VIEWER;

        User user = User.builder()
                .tenantId(request.tenantId())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role(role)
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        log.info("Registered user {} with role {} for tenant {}", saved.getEmail(), saved.getRole(), saved.getTenantId());

        String token = jwtTokenProvider.generateToken(
                saved.getId(),
                saved.getTenantId(),
                saved.getEmail(),
                saved.getRole().name()
        );

        return new AuthResponse(
                token,
                saved.getId(),
                saved.getTenantId(),
                saved.getEmail(),
                saved.getFirstName(),
                saved.getLastName(),
                saved.getRole()
        );
    }
}

