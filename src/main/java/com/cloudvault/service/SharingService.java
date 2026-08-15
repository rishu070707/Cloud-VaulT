package com.cloudvault.service;

import com.cloudvault.dto.FileShareDto;
import com.cloudvault.dto.ShareRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SharingService {
    FileShareDto createShare(Long fileId, ShareRequest request);
    Page<FileShareDto> getShares(Long fileId, Pageable pageable);
    void deleteShare(Long fileId, Long shareId);
    Page<FileShareDto> getSharedWithMe(Pageable pageable);
    boolean canUserAccessFile(Long fileId, Long userId);
}
