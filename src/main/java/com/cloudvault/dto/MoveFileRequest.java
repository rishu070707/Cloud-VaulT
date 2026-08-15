package com.cloudvault.dto;

import jakarta.validation.constraints.NotNull;

public record MoveFileRequest(@NotNull(message = "Folder ID is required") Long folderId) {}
