package com.cloudvault.repository;

import com.cloudvault.entity.MultipartUpload;
import com.cloudvault.entity.UploadPart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UploadPartRepository extends JpaRepository<UploadPart, Long> {
    Optional<UploadPart> findByMultipartUploadAndPartNumber(MultipartUpload multipartUpload, Integer partNumber);
    List<UploadPart> findByMultipartUploadOrderByPartNumberAsc(MultipartUpload multipartUpload);
    void deleteByMultipartUpload(MultipartUpload multipartUpload);
}
