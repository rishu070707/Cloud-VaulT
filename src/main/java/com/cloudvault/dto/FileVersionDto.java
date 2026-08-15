package com.cloudvault.dto;

import java.time.Instant;

public record FileVersionDto(Long id, Long fileId, Integer versionNumber, String storageKey, Long size, String checksum, String mimeType, Instant createdAt, Long createdBy) {}
