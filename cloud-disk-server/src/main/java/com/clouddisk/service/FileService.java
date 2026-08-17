package com.clouddisk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.clouddisk.dto.FolderTreeNode;
import com.clouddisk.entity.FileEntity;
import com.clouddisk.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileService extends IService<FileEntity> {

    List<FileEntity> getFileList(Long userId, Long parentId);

    FileEntity uploadFile(MultipartFile file, Long userId, Long parentId, String relativePath) throws Exception;

    FileEntity createFolder(String folderName, Long userId, Long parentId);

    void deleteFile(Long fileId, Long userId);

    void renameFile(Long fileId, Long userId, String newName);

    void shareFile(Long fileId, Long userId);

    void unshareFile(Long fileId, Long userId);

    List<FileEntity> getPublicFileList(Long parentId);

    User getSpaceInfo(Long userId);

    void moveFile(Long fileId, Long userId, Long targetParentId);

    List<FolderTreeNode> getFolderTree(Long userId, Long excludeFileId);
}
