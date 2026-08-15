package com.cloudvault.dto;

public record UploadInitiationResponse(String uploadId, Long partSize, Integer totalParts) {}
