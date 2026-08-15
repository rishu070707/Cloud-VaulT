package com.cloudvault.repository;

import com.cloudvault.entity.Folder;
import com.cloudvault.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FolderRepository extends JpaRepository<Folder, Long> {
    Page<Folder> findByOwnerAndParentFolderIsNull(User owner, Pageable pageable);
    Page<Folder> findByOwnerAndParentFolder(User owner, Folder parentFolder, Pageable pageable);
    Optional<Folder> findByIdAndOwner(Long id, User owner);
    boolean existsByIdAndOwner(Long id, User owner);
}
