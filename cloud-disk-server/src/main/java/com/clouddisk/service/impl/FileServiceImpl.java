package com.clouddisk.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.clouddisk.dto.FolderTreeNode;
import com.clouddisk.entity.FileEntity;
import com.clouddisk.entity.User;
import com.clouddisk.mapper.FileMapper;
import com.clouddisk.mapper.UserMapper;
import com.clouddisk.service.FileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class FileServiceImpl extends ServiceImpl<FileMapper, FileEntity> implements FileService {

    @Value("${file.upload.base-path:./uploads/}")
    private String uploadBasePath;

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<FileEntity> getFileList(Long userId, Long parentId) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId);
        // Root: parent_id IS NULL or = 0 (compatible with old data)
        if (parentId == null) {
            wrapper.and(w -> w.isNull(FileEntity::getParentId).or().eq(FileEntity::getParentId, 0L));
        } else {
            wrapper.eq(FileEntity::getParentId, parentId);
        }
        wrapper.orderByDesc(FileEntity::getIsFolder)
               .orderByAsc(FileEntity::getFileName);
        List<FileEntity> list = this.list(wrapper);
        // Populate owner username
        User owner = userMapper.selectById(userId);
        if (owner != null) {
            for (FileEntity f : list) {
                f.setOwnerUsername(owner.getUsername());
                setPreviewUrl(f);
            }
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileEntity uploadFile(MultipartFile file, Long userId, Long parentId, String relativePath) throws Exception {
        // Get user info and check space limit
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        long fileSize = file.getSize();
        if (user.getUsedSpace() + fileSize > user.getSpaceLimit()) {
            throw new RuntimeException("存储空间不足！已用：" + formatSize(user.getUsedSpace())
                    + "，上限：" + formatSize(user.getSpaceLimit())
                    + "，文件大小：" + formatSize(fileSize));
        }

        // Build storage path: uploads/{userId}/{parentId or 0}/{relativePath}/
        String baseDir = uploadBasePath + userId + "/" + (parentId != null ? parentId : 0) + "/";
        if (relativePath != null && !relativePath.isEmpty()) {
            baseDir = uploadBasePath + userId + "/" + relativePath;
            // Ensure the relative path ends with a separator
            if (!baseDir.endsWith("/") && !baseDir.endsWith("\\")) {
                baseDir += "/";
            }
        }

        // Create directories
        File dir = new File(baseDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // Save file to disk
        String storedFileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        File destFile = new File(dir, storedFileName);
        file.transferTo(destFile);

        // Create file entity
        FileEntity fileEntity = new FileEntity();
        fileEntity.setUserId(userId);
        fileEntity.setFileName(file.getOriginalFilename());
        fileEntity.setFilePath(baseDir + storedFileName);
        fileEntity.setFileSize(fileSize);
        fileEntity.setFileType(FileUtil.extName(file.getOriginalFilename()));
        fileEntity.setContentType(file.getContentType());
        fileEntity.setIsFolder(0);
        fileEntity.setParentId(parentId != null ? parentId : null);
        fileEntity.setIsShared(0);

        // Check if parent folder is shared, auto-share the new file
        if (parentId != null && parentId > 0) {
            FileEntity parentEntity = this.getById(parentId);
            if (parentEntity != null && parentEntity.getIsShared() == 1) {
                fileEntity.setIsShared(1);
                fileEntity.setSharedBy(userId);
            }
        }

        this.save(fileEntity);

        // Update user's used space
        user.setUsedSpace(user.getUsedSpace() + fileSize);
        userMapper.updateById(user);

        return fileEntity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileEntity createFolder(String folderName, Long userId, Long parentId) {
        if (StrUtil.isBlank(folderName)) {
            throw new RuntimeException("文件夹名称不能为空");
        }

        // Check if folder with same name exists (handle both NULL and 0 for root)
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId)
               .eq(FileEntity::getFileName, folderName)
               .eq(FileEntity::getIsFolder, 1);
        if (parentId != null) {
            wrapper.eq(FileEntity::getParentId, parentId);
        } else {
            wrapper.and(w -> w.isNull(FileEntity::getParentId).or().eq(FileEntity::getParentId, 0L));
        }
        if (this.count(wrapper) > 0) {
            throw new RuntimeException("已存在同名文件夹");
        }

        FileEntity folder = new FileEntity();
        folder.setUserId(userId);
        folder.setFileName(folderName);
        folder.setFileSize(0L);
        folder.setIsFolder(1);
        folder.setParentId(parentId != null ? parentId : null);
        folder.setIsShared(0);

        // If parent folder is shared, auto-share
        if (parentId != null && parentId > 0) {
            FileEntity parentEntity = this.getById(parentId);
            if (parentEntity != null && parentEntity.getIsShared() == 1) {
                folder.setIsShared(1);
                folder.setSharedBy(userId);
            }
        }

        this.save(folder);
        return folder;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(Long fileId, Long userId) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) {
            throw new RuntimeException("文件不存在");
        }
        if (!fileEntity.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此文件");
        }

        if (fileEntity.getIsFolder() == 1) {
            // Recursively delete all files and subfolders
            deleteRecursively(fileId, userId);
        }

        // Delete physical file from disk
        if (fileEntity.getFilePath() != null) {
            File physicalFile = new File(fileEntity.getFilePath());
            if (physicalFile.exists()) {
                physicalFile.delete();
            }
        }

        // Remove file record (soft delete)
        this.removeById(fileId);

        // Update user's used space
        if (fileEntity.getFileSize() != null && fileEntity.getFileSize() > 0) {
            User user = userMapper.selectById(userId);
            if (user != null) {
                long newUsed = user.getUsedSpace() - fileEntity.getFileSize();
                user.setUsedSpace(Math.max(newUsed, 0L));
                userMapper.updateById(user);
            }
        }
    }

    private void deleteRecursively(Long parentId, Long userId) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getParentId, parentId);
        List<FileEntity> children = this.list(wrapper);

        for (FileEntity child : children) {
            if (child.getIsFolder() == 1) {
                deleteRecursively(child.getId(), userId);
            }
            // Delete physical file
            if (child.getFilePath() != null) {
                File physicalFile = new File(child.getFilePath());
                if (physicalFile.exists()) {
                    physicalFile.delete();
                }
            }
            // Update used space
            if (child.getFileSize() != null && child.getFileSize() > 0) {
                User user = userMapper.selectById(userId);
                if (user != null) {
                    long newUsed = user.getUsedSpace() - child.getFileSize();
                    user.setUsedSpace(Math.max(newUsed, 0L));
                    userMapper.updateById(user);
                }
            }
            child.setIsShared(0);
            this.removeById(child.getId());
        }
    }

    @Override
    public void renameFile(Long fileId, Long userId, String newName) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) {
            throw new RuntimeException("文件不存在");
        }
        if (!fileEntity.getUserId().equals(userId)) {
            throw new RuntimeException("无权重命名此文件");
        }
        if (StrUtil.isBlank(newName)) {
            throw new RuntimeException("新名称不能为空");
        }

        fileEntity.setFileName(newName.trim());
        this.updateById(fileEntity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void shareFile(Long fileId, Long userId) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) {
            throw new RuntimeException("文件不存在");
        }
        if (!fileEntity.getUserId().equals(userId)) {
            throw new RuntimeException("无权分享此文件");
        }

        // Set the file/folder as shared
        shareRecursively(fileId, userId);
    }

    private void shareRecursively(Long fileId, Long userId) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) return;

        fileEntity.setIsShared(1);
        fileEntity.setSharedBy(userId);
        this.updateById(fileEntity);

        // If it's a folder, recursively share all children
        if (fileEntity.getIsFolder() == 1) {
            LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(FileEntity::getParentId, fileId);
            List<FileEntity> children = this.list(wrapper);
            for (FileEntity child : children) {
                shareRecursively(child.getId(), userId);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unshareFile(Long fileId, Long userId) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) {
            throw new RuntimeException("文件不存在");
        }
        if (!fileEntity.getUserId().equals(userId)) {
            throw new RuntimeException("无权取消分享");
        }

        unshareRecursively(fileId);
    }

    private void unshareRecursively(Long fileId) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) return;

        fileEntity.setIsShared(0);
        fileEntity.setSharedBy(null);
        this.updateById(fileEntity);

        // If it's a folder, recursively unshare all children
        if (fileEntity.getIsFolder() == 1) {
            LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(FileEntity::getParentId, fileId);
            List<FileEntity> children = this.list(wrapper);
            for (FileEntity child : children) {
                unshareRecursively(child.getId());
            }
        }
    }

    @Override
    public List<FileEntity> getPublicFileList(Long parentId) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getIsShared, 1)
               .eq(parentId != null, FileEntity::getParentId, parentId != null ? parentId : 0L)
               .orderByDesc(FileEntity::getIsFolder)
               .orderByAsc(FileEntity::getFileName);
        List<FileEntity> list = this.list(wrapper);
        // Populate sharer username
        for (FileEntity f : list) {
            if (f.getSharedBy() != null) {
                User sharer = userMapper.selectById(f.getSharedBy());
                if (sharer != null) {
                    f.setSharedByUsername(sharer.getNickname() != null ? sharer.getNickname() : sharer.getUsername());
                }
            }
            setPreviewUrl(f);
        }
        return list;
    }

    /**
     * Set preview URL by converting absolute file path to HTTP accessible path
     */
    private void setPreviewUrl(FileEntity f) {
        if (f.getIsFolder() == 1 || f.getFilePath() == null) {
            return;
        }
        try {
            f.setPreviewUrl("/cloud-disk/api/file/preview?fileId=" + f.getId());
        } catch (Exception e) {
            // Ignore - preview URL will be null
        }
    }

    @Override
    public User getSpaceInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setPassword(null);
        }
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void moveFile(Long fileId, Long userId, Long targetParentId) {
        FileEntity fileEntity = this.getById(fileId);
        if (fileEntity == null) {
            throw new RuntimeException("文件不存在");
        }
        if (!fileEntity.getUserId().equals(userId)) {
            throw new RuntimeException("无权移动此文件");
        }

        // Normalize: treat 0 and null both as root
        if (targetParentId == null || targetParentId == 0L) targetParentId = null;
        Long currentParentId = fileEntity.getParentId();
        if (currentParentId == null || currentParentId == 0L) currentParentId = null;

        // Cannot move to itself
        if (fileId.equals(targetParentId)) {
            throw new RuntimeException("不能将文件移动到自身");
        }

        // Cannot move to current location (both null = both root, or both same id)
        boolean sameLocation = (currentParentId == null && targetParentId == null)
                || (currentParentId != null && currentParentId.equals(targetParentId));
        if (sameLocation) {
            throw new RuntimeException("目标目录与当前目录相同");
        }

        // If moving a folder, ensure target is not a descendant
        if (fileEntity.getIsFolder() == 1 && targetParentId != null) {
            if (isDescendant(fileId, targetParentId)) {
                throw new RuntimeException("不能将文件夹移动到其子目录中");
            }
        }

        // Check if a file/folder with same name exists in target
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId)
               .eq(FileEntity::getFileName, fileEntity.getFileName());
        if (targetParentId == null) {
            wrapper.isNull(FileEntity::getParentId);
        } else {
            wrapper.eq(FileEntity::getParentId, targetParentId);
        }
        if (this.count(wrapper) > 0) {
            throw new RuntimeException("目标目录已存在同名文件或文件夹");
        }

        // Use explicit update to ensure only parent_id is changed
        LambdaUpdateWrapper<FileEntity> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(FileEntity::getId, fileId)
                     .set(FileEntity::getParentId, targetParentId);
        boolean updated = this.update(updateWrapper);
        if (!updated) {
            throw new RuntimeException("移动文件失败，请重试");
        }
    }

    private boolean isDescendant(Long ancestorId, Long checkId) {
        if (checkId == null || checkId == 0) return false;
        if (ancestorId.equals(checkId)) return true;
        FileEntity entity = this.getById(checkId);
        if (entity == null || entity.getParentId() == null || entity.getParentId() == 0) return false;
        return isDescendant(ancestorId, entity.getParentId());
    }

    @Override
    public List<FolderTreeNode> getFolderTree(Long userId, Long excludeFileId) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId)
               .eq(FileEntity::getIsFolder, 1)
               .orderByAsc(FileEntity::getFileName);
        List<FileEntity> allFolders = this.list(wrapper);

        // Exclude the file itself and its descendants from the tree
        if (excludeFileId != null) {
            List<Long> excludedIds = new ArrayList<>();
            excludedIds.add(excludeFileId);
            collectDescendantIds(excludeFileId, excludedIds);
            allFolders.removeIf(f -> excludedIds.contains(f.getId()));
        }

        return buildFolderTree(allFolders, 0L);
    }

    private void collectDescendantIds(Long parentId, List<Long> ids) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getParentId, parentId);
        List<FileEntity> children = this.list(wrapper);
        for (FileEntity child : children) {
            ids.add(child.getId());
            if (child.getIsFolder() == 1) {
                collectDescendantIds(child.getId(), ids);
            }
        }
    }

    private List<FolderTreeNode> buildFolderTree(List<FileEntity> folders, Long parentId) {
        List<FolderTreeNode> tree = new ArrayList<>();
        for (FileEntity folder : folders) {
            Long pId = folder.getParentId() != null ? folder.getParentId() : 0L;
            if (pId.equals(parentId)) {
                FolderTreeNode node = new FolderTreeNode(folder.getId(), folder.getFileName());
                node.setChildren(buildFolderTree(folders, folder.getId()));
                tree.add(node);
            }
        }
        return tree;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + "B";
        if (bytes < 1024 * 1024) return String.format("%.2fKB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.2fMB", bytes / (1024.0 * 1024));
        return String.format("%.2fGB", bytes / (1024.0 * 1024 * 1024));
    }
}
