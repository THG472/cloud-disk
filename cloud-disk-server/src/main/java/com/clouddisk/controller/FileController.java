package com.clouddisk.controller;

import com.clouddisk.dto.FolderTreeNode;
import com.clouddisk.dto.Result;
import com.clouddisk.entity.FileEntity;
import com.clouddisk.entity.User;
import com.clouddisk.service.FileService;
import com.clouddisk.service.PreviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/file")
public class FileController {

    @Autowired
    private FileService fileService;

    @Autowired
    private PreviewService previewService;

    /**
     * List personal disk files
     */
    @GetMapping("/list")
    public Result<List<FileEntity>> getFileList(@RequestParam Long userId,
                                                 @RequestParam(required = false) Long parentId) {
        try {
            List<FileEntity> list = fileService.getFileList(userId, parentId);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Upload file
     */
    @PostMapping("/upload")
    public Result<FileEntity> uploadFile(@RequestParam("file") MultipartFile file,
                                          @RequestParam Long userId,
                                          @RequestParam(required = false) Long parentId,
                                          @RequestParam(required = false) String relativePath) {
        try {
            FileEntity fileEntity = fileService.uploadFile(file, userId, parentId, relativePath);
            return Result.success(fileEntity);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Create folder
     */
    @PostMapping("/mkdir")
    public Result<FileEntity> createFolder(@RequestParam String folderName,
                                            @RequestParam Long userId,
                                            @RequestParam(required = false) Long parentId) {
        try {
            FileEntity folder = fileService.createFolder(folderName, userId, parentId);
            return Result.success(folder);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Delete file or folder
     */
    @PostMapping("/delete")
    public Result<?> deleteFile(@RequestParam Long fileId, @RequestParam Long userId) {
        try {
            fileService.deleteFile(fileId, userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Rename file or folder
     */
    @PostMapping("/rename")
    public Result<?> renameFile(@RequestParam Long fileId,
                                 @RequestParam Long userId,
                                 @RequestParam String newName) {
        try {
            fileService.renameFile(fileId, userId, newName);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Share file/folder to public disk
     */
    @PostMapping("/share")
    public Result<?> shareFile(@RequestParam Long fileId, @RequestParam Long userId) {
        try {
            fileService.shareFile(fileId, userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Revoke sharing (remove from public disk)
     */
    @PostMapping("/unshare")
    public Result<?> unshareFile(@RequestParam Long fileId, @RequestParam Long userId) {
        try {
            fileService.unshareFile(fileId, userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * List public disk files
     */
    @GetMapping("/public")
    public Result<List<FileEntity>> getPublicFileList(@RequestParam(required = false) Long parentId) {
        try {
            List<FileEntity> list = fileService.getPublicFileList(parentId);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Get user space info
     */
    @GetMapping("/space")
    public Result<User> getSpaceInfo(@RequestParam Long userId) {
        try {
            User user = fileService.getSpaceInfo(userId);
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Move file/folder to another directory
     */
    @PostMapping("/move")
    public Result<?> moveFile(@RequestParam Long fileId,
                               @RequestParam Long userId,
                               @RequestParam(required = false) Long targetParentId) {
        try {
            fileService.moveFile(fileId, userId, targetParentId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Get folder tree for move dialog
     */
    @GetMapping("/folderTree")
    public Result<List<FolderTreeNode>> getFolderTree(@RequestParam Long userId,
                                                       @RequestParam(required = false) Long excludeFileId) {
        try {
            List<FolderTreeNode> tree = fileService.getFolderTree(userId, excludeFileId);
            return Result.success(tree);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Download file
     */
    @GetMapping("/download")
    public ResponseEntity<Resource> downloadFile(@RequestParam Long fileId) {
        FileEntity fileEntity = fileService.getById(fileId);
        if (fileEntity == null || fileEntity.getIsFolder() == 1) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(fileEntity.getFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(file);
        String encodedFileName;
        try {
            encodedFileName = URLEncoder.encode(fileEntity.getFileName(), "UTF-8")
                    .replaceAll("\\+", "%20");
        } catch (Exception e) {
            encodedFileName = "download";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encodedFileName)
                .body(resource);
    }

    /**
     * Preview file (inline display, no download)
     */
    @GetMapping("/preview")
    public ResponseEntity<?> previewFile(@RequestParam Long fileId) {
        FileEntity fileEntity = fileService.getById(fileId);
        if (fileEntity == null || fileEntity.getIsFolder() == 1) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(fileEntity.getFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        String ext = fileEntity.getFileType();
        if (ext != null) {
            ext = ext.toLowerCase();
        }

        // For Office documents, convert to HTML
        if (isOfficeDoc(ext)) {
            try {
                String html = previewService.convertToHtml(fileEntity.getFilePath());
                return ResponseEntity.ok()
                        .contentType(MediaType.TEXT_HTML)
                        .body(html);
            } catch (Exception e) {
                return ResponseEntity.ok()
                        .contentType(MediaType.TEXT_HTML)
                        .body("<html><body><p style='color:red;padding:20px;'>预览失败：" + e.getMessage() + "</p></body></html>");
            }
        }

        // For images and PDF, serve file directly with inline disposition
        Resource resource = new FileSystemResource(file);
        MediaType mediaType = resolveMediaType(ext);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(resource);
    }

    private boolean isOfficeDoc(String ext) {
        return ext != null && Arrays.asList("doc", "docx", "xls", "xlsx").contains(ext);
    }

    private MediaType resolveMediaType(String ext) {
        if (ext == null) return MediaType.APPLICATION_OCTET_STREAM;
        switch (ext.toLowerCase()) {
            case "pdf":  return MediaType.APPLICATION_PDF;
            case "png":  return MediaType.IMAGE_PNG;
            case "jpg":
            case "jpeg": return MediaType.IMAGE_JPEG;
            case "gif":  return MediaType.IMAGE_GIF;
            case "bmp":  return MediaType.parseMediaType("image/bmp");
            case "svg":  return MediaType.parseMediaType("image/svg+xml");
            case "webp": return MediaType.parseMediaType("image/webp");
            case "ico":  return MediaType.parseMediaType("image/x-icon");
            case "doc":  return MediaType.parseMediaType("application/msword");
            case "docx": return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "xls":  return MediaType.parseMediaType("application/vnd.ms-excel");
            case "xlsx": return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            default:     return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
