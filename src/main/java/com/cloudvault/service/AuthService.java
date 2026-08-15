package com.cloudvault.service;

import com.cloudvault.dto.AuthRequest;
import com.cloudvault.dto.AuthResponse;
import com.cloudvault.dto.LoginRequest;
import com.cloudvault.dto.UserDto;

public interface AuthService {
    AuthResponse register(AuthRequest request);
    AuthResponse login(LoginRequest request);
    UserDto getCurrentUser();
}
