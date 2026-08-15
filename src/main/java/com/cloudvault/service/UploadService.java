package com.cloudvault.service;

import com.cloudvault.dto.FileMetadataDto;
import com.cloudvault.dto.UploadInitiationRequest;
import com.cloudvault.dto.UploadInitiationResponse;
import com.cloudvault.dto.UploadStatusDto;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface UploadService {
    UploadInitiationResponse initiateUpload(UploadInitiationRequest request);
    UploadStatusDto getUploadStatus(String uploadId);
    void uploadPart(String uploadId, Integer partNumber, MultipartFile file) throws IOException;
    FileMetadataDto completeUpload(String uploadId);
    void abortUpload(String uploadId);
}
