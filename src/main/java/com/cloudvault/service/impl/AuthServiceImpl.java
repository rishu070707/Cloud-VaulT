package com.cloudvault.service.impl;

import com.cloudvault.dto.AuthRequest;
import com.cloudvault.dto.AuthResponse;
import com.cloudvault.dto.LoginRequest;
import com.cloudvault.dto.UserDto;
import com.cloudvault.entity.User;
import com.cloudvault.exception.ConflictException;
import com.cloudvault.exception.ResourceNotFoundException;
import com.cloudvault.repository.UserRepository;
import com.cloudvault.security.JwtTokenProvider;
import com.cloudvault.service.AuthService;
import com.cloudvault.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public AuthResponse register(AuthRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("User with this email already exists");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .build();

        User saved = userRepository.save(user);
        String token = jwtTokenProvider.generateToken(saved.getId(), saved.getEmail());

        return new AuthResponse(token, "Bearer", saved.getId(), saved.getEmail(), saved.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(token, "Bearer", user.getId(), user.getEmail(), user.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getCurrentUser() {
        User user = securityUtil.getCurrentUser();
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
