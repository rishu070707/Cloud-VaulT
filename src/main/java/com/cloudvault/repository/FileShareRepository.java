package com.cloudvault.repository;

import com.cloudvault.entity.FileRecord;
import com.cloudvault.entity.FileShare;
import com.cloudvault.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileShareRepository extends JpaRepository<FileShare, Long> {
    List<FileShare> findByFile(FileRecord file);
    Page<FileShare> findBySharedWithUser(User user, Pageable pageable);
    Optional<FileShare> findByFileAndSharedWithUser(FileRecord file, User user);
    boolean existsByFileAndSharedWithUser(FileRecord file, User user);
}
