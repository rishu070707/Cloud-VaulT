package com.cloudvault.repository;

import com.cloudvault.entity.FileRecord;
import com.cloudvault.entity.FileVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileVersionRepository extends JpaRepository<FileVersion, Long> {
    List<FileVersion> findByFileOrderByVersionNumberAsc(FileRecord file);
    Optional<FileVersion> findByFileAndVersionNumber(FileRecord file, Integer versionNumber);
    long countByFile(FileRecord file);
}
