package com.cloudvault.service.impl;

import com.cloudvault.dto.FileMetadataDto;
import com.cloudvault.dto.UploadInitiationRequest;
import com.cloudvault.dto.UploadInitiationResponse;
import com.cloudvault.dto.UploadStatusDto;
import com.cloudvault.entity.FileRecord;
import com.cloudvault.entity.FileVersion;
import com.cloudvault.entity.Folder;
import com.cloudvault.entity.MultipartUpload;
import com.cloudvault.entity.UploadPart;
import com.cloudvault.entity.User;
import com.cloudvault.entity.enumeration.UploadStatus;
import com.cloudvault.exception.InvalidUploadException;
import com.cloudvault.exception.ResourceNotFoundException;
import com.cloudvault.exception.UnauthorizedAccessException;
import com.cloudvault.exception.UploadNotFoundException;
import com.cloudvault.exception.ValidationException;
import com.cloudvault.repository.FileRecordRepository;
import com.cloudvault.repository.FileVersionRepository;
import com.cloudvault.repository.FolderRepository;
import com.cloudvault.repository.MultipartUploadRepository;
import com.cloudvault.repository.UploadPartRepository;
import com.cloudvault.service.UploadService;
import com.cloudvault.storage.StorageService;
import com.cloudvault.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {

    private static final Logger log = LoggerFactory.getLogger(UploadServiceImpl.class);

    private final MultipartUploadRepository multipartUploadRepository;
    private final UploadPartRepository uploadPartRepository;
    private final FolderRepository folderRepository;
    private final FileRecordRepository fileRecordRepository;
    private final FileVersionRepository fileVersionRepository;
    private final StorageService storageService;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public UploadInitiationResponse initiateUpload(UploadInitiationRequest request) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = null;
        if (request.folderId() != null) {
            folder = folderRepository.findById(request.folderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
            if (!Objects.equals(folder.getOwner().getId(), currentUser.getId())) {
                throw new UnauthorizedAccessException("You do not own this folder");
            }
        }

        if (request.fileSize() <= 0 || request.partSize() <= 0) {
            throw new ValidationException("File size and part size must be positive");
        }

        int totalParts = (int) Math.ceil((double) request.fileSize() / request.partSize());
        String uploadId = UUID.randomUUID().toString();
        String storageKey = "users/%d/uploads/%s/object".formatted(currentUser.getId(), uploadId);

        MultipartUpload upload = MultipartUpload.builder()
                .uploadId(uploadId)
                .fileName(request.fileName())
                .owner(currentUser)
                .folder(folder)
                .totalSize(request.fileSize())
                .totalParts(totalParts)
                .uploadedParts(0)
                .status(UploadStatus.INITIATED)
                .storageKey(storageKey)
                .build();

        multipartUploadRepository.save(upload);
        log.info("Multipart upload initiated for user {} file {}", currentUser.getId(), request.fileName());
        return new UploadInitiationResponse(uploadId, request.partSize(), totalParts);
    }

    @Override
    @Transactional(readOnly = true)
    public UploadStatusDto getUploadStatus(String uploadId) {
        User currentUser = securityUtil.getCurrentUser();
        MultipartUpload upload = multipartUploadRepository.findByUploadIdAndOwner(uploadId, currentUser)
                .orElseThrow(() -> new UploadNotFoundException("Upload not found"));

        List<UploadPart> parts = uploadPartRepository.findByMultipartUploadOrderByPartNumberAsc(upload);
        List<Integer> uploadedParts = parts.stream().map(UploadPart::getPartNumber).toList();
        List<Integer> remainingParts = new ArrayList<>();
        for (int i = 1; i <= upload.getTotalParts(); i++) {
            if (!uploadedParts.contains(i)) {
                remainingParts.add(i);
            }
        }

        return new UploadStatusDto(upload.getUploadId(), upload.getStatus().name(), upload.getTotalParts(), uploadedParts, remainingParts);
    }

    @Override
    @Transactional
    public void uploadPart(String uploadId, Integer partNumber, MultipartFile file) throws IOException {
        User currentUser = securityUtil.getCurrentUser();
        MultipartUpload upload = multipartUploadRepository.findByUploadIdAndOwner(uploadId, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("Upload not found"));

        if (partNumber == null || partNumber < 1 || partNumber > upload.getTotalParts()) {
            throw new InvalidUploadException("Part number is invalid");
        }

        String eTag = storageService.uploadPart(upload.getUploadId(), upload.getStorageKey(), partNumber, file.getInputStream(), file.getSize());

        uploadPartRepository.findByMultipartUploadAndPartNumber(upload, partNumber)
                .ifPresentOrElse(existing -> {
                    existing.setEtag(eTag);
                    existing.setSize(file.getSize());
                    existing.setUploadedAt(Instant.now());
                    uploadPartRepository.save(existing);
                }, () -> {
                    UploadPart part = UploadPart.builder()
                            .multipartUpload(upload)
                            .partNumber(partNumber)
                            .etag(eTag)
                            .size(file.getSize())
                            .build();
                    uploadPartRepository.save(part);
                });

        upload.setStatus(UploadStatus.IN_PROGRESS);
        upload.setUploadedParts(uploadPartRepository.findByMultipartUploadOrderByPartNumberAsc(upload).size());
        multipartUploadRepository.save(upload);
    }

    @Override
    @Transactional
    public FileMetadataDto completeUpload(String uploadId) {
        User currentUser = securityUtil.getCurrentUser();
        MultipartUpload upload = multipartUploadRepository.findByUploadIdAndOwner(uploadId, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("Upload not found"));

        List<UploadPart> parts = uploadPartRepository.findByMultipartUploadOrderByPartNumberAsc(upload);
        if (parts.size() != upload.getTotalParts()) {
            throw new InvalidUploadException("Upload is incomplete. Missing required parts");
        }

        List<StorageService.UploadedPart> completedParts = new ArrayList<>();
        for (UploadPart part : parts) {
            completedParts.add(new StorageService.UploadedPart(part.getPartNumber(), part.getEtag()));
        }

        storageService.completeMultipartUpload(upload.getUploadId(), upload.getStorageKey(), completedParts);
        upload.setStatus(UploadStatus.COMPLETED);
        multipartUploadRepository.save(upload);

        FileRecord fileRecord = FileRecord.builder()
                .name(upload.getFileName())
                .owner(currentUser)
                .folder(upload.getFolder())
                .mimeType("application/octet-stream")
                .size(upload.getTotalSize())
                .storageKey(upload.getStorageKey())
                .checksum(UUID.randomUUID().toString())
                .build();

        FileRecord savedFile = fileRecordRepository.save(fileRecord);
        FileVersion version = FileVersion.builder()
                .file(savedFile)
                .versionNumber(1)
                .storageKey(upload.getStorageKey())
                .size(upload.getTotalSize())
                .checksum(fileRecord.getChecksum())
                .mimeType(fileRecord.getMimeType())
                .createdBy(currentUser)
                .build();

        FileVersion savedVersion = fileVersionRepository.save(version);
        savedFile.setCurrentVersion(savedVersion);
        fileRecordRepository.save(savedFile);

        return new FileMetadataDto(
                savedFile.getId(),
                savedFile.getName(),
                savedFile.getOwner().getId(),
                savedFile.getFolder() != null ? savedFile.getFolder().getId() : null,
                savedFile.getCurrentVersion() != null ? savedFile.getCurrentVersion().getId() : null,
                savedFile.getMimeType(),
                savedFile.getSize(),
                savedFile.getStorageKey(),
                savedFile.getChecksum(),
                savedFile.getCreatedAt(),
                savedFile.getUpdatedAt(),
                savedFile.getDeletedAt()
        );
    }

    @Override
    @Transactional
    public void abortUpload(String uploadId) {
        User currentUser = securityUtil.getCurrentUser();
        MultipartUpload upload = multipartUploadRepository.findByUploadIdAndOwner(uploadId, currentUser)
                .orElseThrow(() -> new ResourceNotFoundException("Upload not found"));
        try {
            storageService.abortMultipartUpload(upload.getUploadId(), upload.getStorageKey());
        } finally {
            upload.setStatus(UploadStatus.ABORTED);
            multipartUploadRepository.save(upload);
        }
    }
}
