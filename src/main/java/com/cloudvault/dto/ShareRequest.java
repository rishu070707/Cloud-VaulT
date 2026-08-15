package com.cloudvault.dto;

import com.cloudvault.entity.enumeration.Permission;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ShareRequest(
        @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
        @NotNull(message = "Permission is required") Permission permission
) {}
