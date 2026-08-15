package com.cloudvault.controller;

import com.cloudvault.dto.FileMetadataDto;
import com.cloudvault.dto.UploadInitiationRequest;
import com.cloudvault.dto.UploadInitiationResponse;
import com.cloudvault.dto.UploadStatusDto;
import com.cloudvault.service.UploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
@Tag(name = "Uploads", description = "Multipart upload lifecycle APIs")
public class UploadController {

    private final UploadService uploadService;

    @Operation(summary = "Initiate a resumable multipart upload", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/initiate")
    public ResponseEntity<UploadInitiationResponse> initiate(@Valid @RequestBody UploadInitiationRequest request) {
        return ResponseEntity.ok(uploadService.initiateUpload(request));
    }

    @Operation(summary = "Get upload status and missing parts", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/{uploadId}")
    public ResponseEntity<UploadStatusDto> getStatus(@PathVariable String uploadId) {
        return ResponseEntity.ok(uploadService.getUploadStatus(uploadId));
    }

    @Operation(summary = "Upload a single chunk for a multipart upload", security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/{uploadId}/parts/{partNumber}")
    public ResponseEntity<Void> uploadPart(@PathVariable String uploadId,
                                         @PathVariable Integer partNumber,
                                         @RequestParam("file") MultipartFile file) {
        uploadService.uploadPart(uploadId, partNumber, file);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Complete a multipart upload and create file metadata", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/{uploadId}/complete")
    public ResponseEntity<FileMetadataDto> complete(@PathVariable String uploadId) {
        return ResponseEntity.ok(uploadService.completeUpload(uploadId));
    }

    @Operation(summary = "Abort a multipart upload", security = @SecurityRequirement(name = "bearerAuth"))
    @DeleteMapping("/{uploadId}")
    public ResponseEntity<Void> abort(@PathVariable String uploadId) {
        uploadService.abortUpload(uploadId);
        return ResponseEntity.noContent().build();
    }
}
