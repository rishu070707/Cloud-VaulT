package com.cloudvault.service;

import com.cloudvault.dto.CreateFolderRequest;
import com.cloudvault.dto.FolderDto;
import com.cloudvault.dto.UpdateFolderRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FolderService {
    FolderDto createFolder(CreateFolderRequest request);
    FolderDto getFolder(Long id);
    Page<FolderDto> getChildren(Long folderId, Pageable pageable);
    FolderDto updateFolder(Long id, UpdateFolderRequest request);
    void deleteFolder(Long id);
}
