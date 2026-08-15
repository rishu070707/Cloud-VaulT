package com.cloudvault.service.impl;

import com.cloudvault.dto.CreateFolderRequest;
import com.cloudvault.dto.FolderDto;
import com.cloudvault.dto.UpdateFolderRequest;
import com.cloudvault.entity.Folder;
import com.cloudvault.entity.User;
import com.cloudvault.exception.ResourceNotFoundException;
import com.cloudvault.exception.UnauthorizedAccessException;
import com.cloudvault.exception.ValidationException;
import com.cloudvault.repository.FolderRepository;
import com.cloudvault.service.FolderService;
import com.cloudvault.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FolderServiceImpl implements FolderService {

    private final FolderRepository folderRepository;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public FolderDto createFolder(CreateFolderRequest request) {
        User currentUser = securityUtil.getCurrentUser();
        Folder parent = null;
        if (request.parentFolderId() != null) {
            parent = folderRepository.findById(request.parentFolderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent folder not found"));
            if (!parent.getOwner().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("You do not own this parent folder");
            }
            if (parent.getParentFolder() != null && parent.getParentFolder().getId().equals(parent.getId())) {
                throw new ValidationException("Invalid parent folder relationship");
            }
        }

        Folder folder = Folder.builder()
                .name(request.name())
                .owner(currentUser)
                .parentFolder(parent)
                .build();

        Folder saved = folderRepository.save(folder);
        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public FolderDto getFolder(Long id) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        if (!folder.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not own this folder");
        }
        return toDto(folder);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FolderDto> getChildren(Long folderId, Pageable pageable) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        if (!folder.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not have access to this folder");
        }
        return folderRepository.findByOwnerAndParentFolder(currentUser, folder, pageable)
                .map(this::toDto);
    }

    @Override
    @Transactional
    public FolderDto updateFolder(Long id, UpdateFolderRequest request) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        if (!folder.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not own this folder");
        }
        folder.setName(request.name());
        return toDto(folderRepository.save(folder));
    }

    @Override
    @Transactional
    public void deleteFolder(Long id) {
        User currentUser = securityUtil.getCurrentUser();
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        if (!folder.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedAccessException("You do not own this folder");
        }
        folderRepository.delete(folder);
    }

    private FolderDto toDto(Folder folder) {
        return new FolderDto(
                folder.getId(),
                folder.getName(),
                folder.getOwner() != null ? folder.getOwner().getId() : null,
                folder.getParentFolder() != null ? folder.getParentFolder().getId() : null,
                folder.getCreatedAt(),
                folder.getUpdatedAt()
        );
    }
}
