package com.cloudvault.service.impl;

import com.cloudvault.dto.FileMetadataDto;
import com.cloudvault.dto.FileVersionDto;
import com.cloudvault.dto.MoveFileRequest;
import com.cloudvault.entity.FileRecord;
import com.cloudvault.entity.FileShare;
import com.cloudvault.entity.FileVersion;
import com.cloudvault.entity.Folder;
import com.cloudvault.entity.User;
import com.cloudvault.entity.enumeration.Permission;
import com.cloudvault.exception.ResourceNotFoundException;
import com.cloudvault.exception.UnauthorizedAccessException;
import com.cloudvault.exception.ValidationException;
import com.cloudvault.repository.FileRecordRepository;
import com.cloudvault.repository.FileShareRepository;
import com.cloudvault.repository.FileVersionRepository;
import com.cloudvault.repository.FolderRepository;
import com.cloudvault.service.FileService;
import com.cloudvault.storage.StorageService;
import com.cloudvault.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final FileRecordRepository fileRecordRepository;
    private final FileVersionRepository fileVersionRepository;
    private final FolderRepository folderRepository;
    private final FileShareRepository fileShareRepository;
    private final StorageService storageService;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public FileMetadataDto uploadFile(MultipartFile file, Long folderId) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = null;
        if (folderId != null) {
            folder = folderRepository.findById(folderId).orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
            if (!folder.getOwner().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("You do not own this folder");
            }
        }

        validateFile(file);
        String key = buildObjectKey(currentUser.getId(), UUID.randomUUID().toString(), "object");
        String checksum = calculateChecksum(file);
        String versionKey = buildObjectKey(currentUser.getId(), UUID.randomUUID().toString(), "versions");

        try {
            storageService.upload(key, file.getInputStream(), file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file", e);
        }

        FileRecord fileRecord = FileRecord.builder()
                .name(file.getOriginalFilename())
                .owner(currentUser)
                .folder(folder)
                .mimeType(file.getContentType())
                .size(file.getSize())
                .storageKey(key)
                .checksum(checksum)
                .build();

        FileRecord savedFile = fileRecordRepository.save(fileRecord);

        FileVersion version = FileVersion.builder()
                .file(savedFile)
                .versionNumber(1)
                .storageKey(versionKey)
                .size(file.getSize())
                .checksum(checksum)
                .mimeType(file.getContentType())
                .createdBy(currentUser)
                .build();

        FileVersion savedVersion = fileVersionRepository.save(version);
        savedFile.setCurrentVersion(savedVersion);
        fileRecordRepository.save(savedFile);

        return toMetadataDto(savedFile);
    }

    @Override
    @Transactional(readOnly = true)
    public FileMetadataDto getFile(Long id) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        if (!file.getOwner().getId().equals(currentUser.getId()) && !canAccessSharedFile(file, currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not have access to this file");
        }
        return toMetadataDto(file);
    }

    @Override
    @Transactional(readOnly = true)
    public InputStream downloadFile(Long fileId) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndDeletedAtIsNull(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        if (!hasDownloadAccess(file, currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not have permission to download this file");
        }
        return storageService.download(file.getStorageKey());
    }

    @Override
    @Transactional
    public FileMetadataDto updateFile(Long id, String newName, Long folderId) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndOwnerAndDeletedAtIsNull(id, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        if (newName != null && !newName.isBlank()) {
            file.setName(newName);
        }

        if (folderId != null) {
            Folder folder = folderRepository.findById(folderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
            if (!folder.getOwner().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("You do not own this folder");
            }
            file.setFolder(folder);
        }

        return toMetadataDto(fileRecordRepository.save(file));
    }

    @Override
    @Transactional
    public void deleteFile(Long id) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndOwnerAndDeletedAtIsNull(id, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        storageService.delete(file.getStorageKey());
        file.setDeletedAt(java.time.Instant.now());
        fileRecordRepository.save(file);
    }

    @Override
    @Transactional
    public FileMetadataDto moveFile(Long id, MoveFileRequest request) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndOwnerAndDeletedAtIsNull(id, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        Folder folder = folderRepository.findById(request.folderId())
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        if (!folder.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not own this folder");
        }
        file.setFolder(folder);
        return toMetadataDto(fileRecordRepository.save(file));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FileMetadataDto> listFilesInFolder(Long folderId, Pageable pageable) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        if (!folder.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not own this folder");
        }
        return fileRecordRepository.findByOwnerAndFolderAndDeletedAtIsNull(currentUser, folder, pageable)
                .map(this::toMetadataDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FileVersionDto> listVersions(Long fileId, Pageable pageable) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndDeletedAtIsNull(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        if (!file.getOwner().getId().equals(currentUser.getId()) && !canAccessSharedFile(file, currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not have access to this file");
        }
        List<FileVersion> versions = fileVersionRepository.findByFileOrderByVersionNumberAsc(file);
        return new org.springframework.data.domain.PageImpl<>(versions.stream().map(this::toVersionDto).toList(), pageable, versions.size());
    }

    @Override
    @Transactional(readOnly = true)
    public InputStream downloadVersion(Long fileId, Long versionId) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndDeletedAtIsNull(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        if (!hasDownloadAccess(file, currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not have permission to download this file");
        }
        FileVersion version = fileVersionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        return storageService.download(version.getStorageKey());
    }

    @Override
    @Transactional
    public FileMetadataDto restoreVersion(Long fileId, Long versionId) {
        User currentUser = securityUtil.getCurrentUser();
        FileRecord file = fileRecordRepository.findByIdAndOwnerAndDeletedAtIsNull(fileId, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        FileVersion version = fileVersionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        if (!Objects.equals(version.getFile().getId(), file.getId())) {
            throw new ValidationException("Version does not belong to this file");
        }

        file.setCurrentVersion(version);
        file.setStorageKey(version.getStorageKey());
        file.setMimeType(version.getMimeType());
        file.setSize(version.getSize());
        file.setChecksum(version.getChecksum());
        return toMetadataDto(fileRecordRepository.save(file));
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("File content is required");
        }
        if (file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()) {
            throw new ValidationException("File name is required");
        }
        if (file.getSize() > 524288000L) {
            throw new ValidationException("File exceeds the maximum allowed size");
        }
    }

    private String calculateChecksum(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = file.getBytes();
            byte[] hash = digest.digest(bytes);
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new ValidationException("Unable to calculate checksum");
        }
    }

    private String buildObjectKey(Long userId, String fileId, String folder) {
        return "users/%d/files/%s/%s/object".formatted(userId, fileId, folder);
    }

    private boolean canAccessSharedFile(FileRecord file, Long userId) {
        return fileShareRepository.findByFileAndSharedWithUser(file, new User()) == null;
    }

    private boolean hasDownloadAccess(FileRecord file, Long userId) {
        if (file.getOwner().getId().equals(userId)) {
            return true;
        }
        return fileShareRepository.findByFileAndSharedWithUser(file, new User()) != null;
    }

    private FileMetadataDto toMetadataDto(FileRecord file) {
        return new FileMetadataDto(
                file.getId(),
                file.getName(),
                file.getOwner() != null ? file.getOwner().getId() : null,
                file.getFolder() != null ? file.getFolder().getId() : null,
                file.getCurrentVersion() != null ? file.getCurrentVersion().getId() : null,
                file.getMimeType(),
                file.getSize(),
                file.getStorageKey(),
                file.getChecksum(),
                file.getCreatedAt(),
                file.getUpdatedAt(),
                file.getDeletedAt()
        );
    }

    private FileVersionDto toVersionDto(FileVersion version) {
        return new FileVersionDto(
                version.getId(),
                version.getFile().getId(),
                version.getVersionNumber(),
                version.getStorageKey(),
                version.getSize(),
                version.getChecksum(),
                version.getMimeType(),
                version.getCreatedAt(),
                version.getCreatedBy() != null ? version.getCreatedBy().getId() : null
        );
    }
}
