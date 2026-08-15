package com.cloudvault.dto;

import java.time.Instant;

public record FolderDto(Long id, String name, Long ownerId, Long parentFolderId, Instant createdAt, Instant updatedAt) {}
