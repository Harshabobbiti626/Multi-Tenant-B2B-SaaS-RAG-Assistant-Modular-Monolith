package com.enterprise.saas.security.service;

import com.enterprise.saas.security.dto.AuthRequest;
import com.enterprise.saas.security.dto.AuthResponse;
import com.enterprise.saas.security.dto.RegisterUserRequest;

public interface AuthService {
    AuthResponse login(AuthRequest request);

    AuthResponse register(RegisterUserRequest request);
}
