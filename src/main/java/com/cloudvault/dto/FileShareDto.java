package com.cloudvault.dto;

import com.cloudvault.entity.enumeration.Permission;

import java.time.Instant;

public record FileShareDto(Long id, Long fileId, Long ownerId, Long sharedWithUserId, Permission permission, Instant createdAt, Instant expiresAt) {}
