package com.cloudvault.controller;

import com.cloudvault.dto.CreateFolderRequest;
import com.cloudvault.dto.FolderDto;
import com.cloudvault.dto.UpdateFolderRequest;
import com.cloudvault.service.FolderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Folders", description = "Folder management APIs")
public class FolderController {

    private final FolderService folderService;

    @Operation(summary = "Create a folder", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/folders")
    public ResponseEntity<FolderDto> createFolder(@Valid @RequestBody CreateFolderRequest request) {
        return ResponseEntity.ok(folderService.createFolder(request));
    }

    @Operation(summary = "Get folder by ID", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/folders/{id}")
    public ResponseEntity<FolderDto> getFolder(@PathVariable Long id) {
        return ResponseEntity.ok(folderService.getFolder(id));
    }

    @Operation(summary = "List child folders", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/folders/{id}/children")
    public ResponseEntity<Page<FolderDto>> getChildren(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(folderService.getChildren(id, PageRequest.of(page, size)));
    }

    @Operation(summary = "Update a folder", security = @SecurityRequirement(name = "bearerAuth"))
    @PatchMapping("/folders/{id}")
    public ResponseEntity<FolderDto> updateFolder(@PathVariable Long id, @Valid @RequestBody UpdateFolderRequest request) {
        return ResponseEntity.ok(folderService.updateFolder(id, request));
    }

    @Operation(summary = "Delete a folder", security = @SecurityRequirement(name = "bearerAuth"))
    @DeleteMapping("/folders/{id}")
    public ResponseEntity<Void> deleteFolder(@PathVariable Long id) {
        folderService.deleteFolder(id);
        return ResponseEntity.noContent().build();
    }
}
