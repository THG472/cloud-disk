package com.clouddisk.controller;

import com.clouddisk.dto.Result;
import com.clouddisk.entity.FileEntity;
import com.clouddisk.entity.ShareLink;
import com.clouddisk.service.ShareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.net.URLEncoder;

@RestController
@RequestMapping("/api/share")
public class ShareController {

    @Autowired
    private ShareService shareService;

    /**
     * Create external share link for a file
     */
    @PostMapping("/create")
    public Result<ShareLink> createShareLink(@RequestParam Long fileId,
                                              @RequestParam Long userId) {
        try {
            ShareLink link = shareService.createShareLink(fileId, userId);
            return Result.success(link);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Verify extraction code (public, no auth required)
     */
    @GetMapping("/verify")
    public Result<ShareLink> verifyShareCode(@RequestParam String code) {
        try {
            ShareLink link = shareService.verifyShareCode(code);
            return Result.success(link);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * Download shared file (public, no auth required)
     */
    @GetMapping("/download")
    public ResponseEntity<Resource> downloadSharedFile(@RequestParam String code) {
        FileEntity fileEntity = shareService.getFileByShareCode(code);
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
}
