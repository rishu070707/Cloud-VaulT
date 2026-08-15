package com.cloudvault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UploadInitiationRequest(
        @NotBlank(message = "File name is required")
        @Size(max = 255, message = "File name cannot exceed 255 characters")
        String fileName,

        @NotNull(message = "File size is required")
        @Positive(message = "File size must be positive")
        Long fileSize,

        @NotBlank(message = "Content type is required")
        String contentType,

        Long folderId,

        @NotNull(message = "Part size is required")
        @Positive(message = "Part size must be positive")
        Long partSize
) {}
