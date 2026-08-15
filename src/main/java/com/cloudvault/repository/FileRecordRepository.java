package com.cloudvault.repository;

import com.cloudvault.entity.FileRecord;
import com.cloudvault.entity.Folder;
import com.cloudvault.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FileRecordRepository extends JpaRepository<FileRecord, Long> {
    Optional<FileRecord> findByIdAndOwnerAndDeletedAtIsNull(Long id, User owner);
    Page<FileRecord> findByOwnerAndFolderAndDeletedAtIsNull(User owner, Folder folder, Pageable pageable);
    Page<FileRecord> findByOwnerAndDeletedAtIsNull(User owner, Pageable pageable);
    Optional<FileRecord> findByIdAndDeletedAtIsNull(Long id);
}
