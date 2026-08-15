package com.cloudvault.repository;

import com.cloudvault.entity.MultipartUpload;
import com.cloudvault.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MultipartUploadRepository extends JpaRepository<MultipartUpload, Long> {
    Optional<MultipartUpload> findByUploadId(String uploadId);
    Optional<MultipartUpload> findByUploadIdAndOwner(String uploadId, User owner);
    boolean existsByUploadIdAndOwner(String uploadId, User owner);
}
