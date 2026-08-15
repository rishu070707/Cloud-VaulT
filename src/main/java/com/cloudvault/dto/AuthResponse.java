package com.cloudvault.dto;

public record AuthResponse(String token, String tokenType, Long userId, String email, String name) {}
