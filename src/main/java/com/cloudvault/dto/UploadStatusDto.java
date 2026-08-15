package com.cloudvault.dto;

import java.util.List;

public record UploadStatusDto(String uploadId, String status, Integer totalParts, List<Integer> uploadedParts, List<Integer> remainingParts) {}
