package com.cloudvault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record FileUploadRequest(
        @NotBlank(message = "File name is required") String name,
        @NotNull(message = "Folder ID is required") Long folderId,
        @Positive(message = "File size must be positive") Long size,
        String mimeType,
        String checksum
) {}
