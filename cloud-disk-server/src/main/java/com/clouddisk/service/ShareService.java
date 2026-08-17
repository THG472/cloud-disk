package com.clouddisk.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.clouddisk.entity.FileEntity;
import com.clouddisk.entity.ShareLink;
import com.clouddisk.mapper.FileMapper;
import com.clouddisk.mapper.ShareLinkMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class ShareService extends ServiceImpl<ShareLinkMapper, ShareLink> {

    @Autowired
    private FileMapper fileMapper;

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;

    /**
     * Create a share link for a file
     */
    public ShareLink createShareLink(Long fileId, Long userId) {
        FileEntity file = fileMapper.selectById(fileId);
        if (file == null || file.getIsFolder() == 1) {
            throw new RuntimeException("文件不存在或无法分享文件夹");
        }

        // Check if already has an active share link
        LambdaQueryWrapper<ShareLink> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShareLink::getFileId, fileId)
               .eq(ShareLink::getUserId, userId);
        ShareLink existing = this.getOne(wrapper);
        if (existing != null) {
            existing.setFileName(file.getFileName());
            existing.setFileSize(file.getFileSize());
            existing.setFileType(file.getFileType());
            return existing;
        }

        // Generate unique share code
        String code;
        int retry = 0;
        do {
            code = generateCode();
            LambdaQueryWrapper<ShareLink> checkWrapper = new LambdaQueryWrapper<>();
            checkWrapper.eq(ShareLink::getShareCode, code);
            if (this.count(checkWrapper) == 0) break;
            retry++;
        } while (retry < 10);

        ShareLink link = new ShareLink();
        link.setFileId(fileId);
        link.setUserId(userId);
        link.setShareCode(code);
        link.setAccessCount(0);
        this.save(link);

        link.setFileName(file.getFileName());
        link.setFileSize(file.getFileSize());
        link.setFileType(file.getFileType());
        return link;
    }

    /**
     * Verify extraction code and return file info
     */
    public ShareLink verifyShareCode(String shareCode) {
        LambdaQueryWrapper<ShareLink> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShareLink::getShareCode, shareCode);
        ShareLink link = this.getOne(wrapper);
        if (link == null) {
            throw new RuntimeException("提取码无效或分享已失效");
        }

        FileEntity file = fileMapper.selectById(link.getFileId());
        if (file == null) {
            throw new RuntimeException("文件已被删除");
        }

        link.setFileName(file.getFileName());
        link.setFileSize(file.getFileSize());
        link.setFileType(file.getFileType());

        // Increment access count
        link.setAccessCount((link.getAccessCount() == null ? 0 : link.getAccessCount()) + 1);
        this.updateById(link);

        return link;
    }

    /**
     * Get file entity by share code (for download)
     */
    public FileEntity getFileByShareCode(String shareCode) {
        LambdaQueryWrapper<ShareLink> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShareLink::getShareCode, shareCode);
        ShareLink link = this.getOne(wrapper);
        if (link == null) {
            return null;
        }
        return fileMapper.selectById(link.getFileId());
    }

    private String generateCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
