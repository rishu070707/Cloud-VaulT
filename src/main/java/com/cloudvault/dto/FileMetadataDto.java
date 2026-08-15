package com.cloudvault.dto;

import java.time.Instant;

public record FileMetadataDto(
        Long id,
        String name,
        Long ownerId,
        Long folderId,
        Long currentVersionId,
        String mimeType,
        Long size,
        String storageKey,
        String checksum,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
) {}
