package com.cloudvault.service;

import com.cloudvault.dto.FileMetadataDto;
import com.cloudvault.dto.FileVersionDto;
import com.cloudvault.dto.MoveFileRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface FileService {
    FileMetadataDto uploadFile(MultipartFile file, Long folderId);
    FileMetadataDto getFile(Long id);
    InputStream downloadFile(Long fileId);
    FileMetadataDto updateFile(Long id, String newName, Long folderId);
    void deleteFile(Long id);
    FileMetadataDto moveFile(Long id, MoveFileRequest request);
    Page<FileMetadataDto> listFilesInFolder(Long folderId, Pageable pageable);
    Page<FileVersionDto> listVersions(Long fileId, Pageable pageable);
    InputStream downloadVersion(Long fileId, Long versionId);
    FileMetadataDto restoreVersion(Long fileId, Long versionId);
}
