package com.novel.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.entity.Chapter;
import com.novel.entity.DownloadPackage;
import com.novel.entity.Novel;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.DownloadPackageMapper;
import com.novel.mapper.NovelMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class DownloadPackageService {
    
    private final DownloadPackageMapper downloadPackageMapper;
    private final ChapterMapper chapterMapper;
    private final NovelMapper novelMapper;
    private final ChapterPurchaseService chapterPurchaseService;
    
    @Value("${app.download.temp-dir:./temp/downloads}")
    private String tempDir;
    
    @Value("${app.download.valid-hours:24}")
    private int validHours;
    
    @Transactional(rollbackFor = Exception.class)
    public DownloadPackage createPackage(Long novelId, List<Long> chapterIds) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new RuntimeException("小说不存在");
        }
        
        List<Chapter> chapters = chapterMapper.selectBatchIds(chapterIds);
        if (chapters.isEmpty()) {
            throw new RuntimeException("章节不存在");
        }
        
        for (Chapter chapter : chapters) {
            if (!chapter.getNovelId().equals(novelId)) {
                throw new RuntimeException("章节不属于该小说");
            }
            
            if (chapter.getIsPaid() != null && chapter.getIsPaid() == 1) {
                if (!chapterPurchaseService.hasPurchased(chapter.getId())) {
                    throw new RuntimeException("章节《" + chapter.getChapterName() + "》未购买，无法下载");
                }
            }
        }
        
        String rawPassword = RandomUtil.randomString(8);
        String passwordHash = DigestUtil.md5Hex(rawPassword);
        
        DownloadPackage pkg = new DownloadPackage();
        pkg.setUserId(userId);
        pkg.setNovelId(novelId);
        pkg.setChapterIds(String.join(",", chapterIds.stream().map(String::valueOf).toList()));
        pkg.setPackageName(novel.getNovelName() + "_章节打包_" + LocalDateTime.now().getDayOfMonth());
        pkg.setPassword(passwordHash);
        pkg.setExpireTime(LocalDateTime.now().plusHours(validHours));
        pkg.setDownloadCount(0);
        pkg.setStatus(1);
        
        downloadPackageMapper.insert(pkg);
        
        String zipPath = generateZipFile(pkg.getId(), chapters, novel, rawPassword);
        pkg.setFileUrl(zipPath);
        downloadPackageMapper.updateById(pkg);
        
        log.info("用户 {} 创建下载包 {}, 有效期至: {}", userId, pkg.getId(), pkg.getExpireTime());
        
        pkg.setPassword(rawPassword);
        
        return pkg;
    }
    
    private String generateZipFile(Long packageId, List<Chapter> chapters, Novel novel, String password) {
        try {
            Path dirPath = Path.of(tempDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }
            
            String fileName = packageId + "_" + IdUtil.getSnowflakeNextIdStr() + ".zip";
            Path zipPath = dirPath.resolve(fileName);
            
            try (FileOutputStream fos = new FileOutputStream(zipPath.toFile());
                 ZipOutputStream zos = new ZipOutputStream(fos, StandardCharsets.UTF_8)) {
                
                for (Chapter chapter : chapters) {
                    String entryName = String.format("第%d章_%s.txt", chapter.getChapterNum(), 
                            chapter.getChapterName().replaceAll("[\\\\/:*?\"<>|]", ""));
                    
                    ZipEntry entry = new ZipEntry(entryName);
                    zos.putNextEntry(entry);
                    
                    String content = buildChapterContent(novel, chapter);
                    zos.write(content.getBytes(StandardCharsets.UTF_8));
                    
                    zos.closeEntry();
                }
            }
            
            return zipPath.toString();
        } catch (Exception e) {
            log.error("生成ZIP文件失败", e);
            throw new RuntimeException("生成下载包失败: " + e.getMessage());
        }
    }
    
    private String buildChapterContent(Novel novel, Chapter chapter) {
        StringBuilder sb = new StringBuilder();
        sb.append("书名：").append(novel.getNovelName()).append("\n");
        sb.append("作者：").append(novel.getAuthorId()).append("\n");
        sb.append("第").append(chapter.getChapterNum()).append("章：").append(chapter.getChapterName()).append("\n");
        sb.append("字数：").append(chapter.getWordCount()).append("\n");
        sb.append("----------------------------------------\n\n");
        sb.append(chapter.getContent());
        sb.append("\n\n----------------------------------------\n");
        sb.append("【本内容仅供个人阅读，禁止非法传播】\n");
        return sb.toString();
    }
    
    public DownloadPackage getPackage(Long packageId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        
        DownloadPackage pkg = downloadPackageMapper.selectById(packageId);
        if (pkg == null) {
            throw new RuntimeException("下载包不存在");
        }
        
        if (!pkg.getUserId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new RuntimeException("无权限访问此下载包");
        }
        
        if (pkg.getStatus() == 0) {
            throw new RuntimeException("下载包已失效");
        }
        
        if (LocalDateTime.now().isAfter(pkg.getExpireTime())) {
            throw new RuntimeException("下载包已过期，请重新生成");
        }
        
        return pkg;
    }
    
    public boolean verifyPassword(Long packageId, String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        
        DownloadPackage pkg = downloadPackageMapper.selectById(packageId);
        if (pkg == null) {
            return false;
        }
        
        String inputHash = DigestUtil.md5Hex(password);
        return inputHash.equals(pkg.getPassword());
    }
    
    public DownloadPackage getPackageForDownload(Long packageId, String password) {
        DownloadPackage pkg = getPackage(packageId);
        
        if (!verifyPassword(packageId, password)) {
            throw new RuntimeException("密码错误");
        }
        
        return pkg;
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void incrementDownloadCount(Long packageId) {
        DownloadPackage pkg = downloadPackageMapper.selectById(packageId);
        if (pkg != null) {
            pkg.setDownloadCount(pkg.getDownloadCount() + 1);
            downloadPackageMapper.updateById(pkg);
        }
    }
    
    public List<DownloadPackage> getUserPackages() {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return List.of();
        }
        
        LambdaQueryWrapper<DownloadPackage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DownloadPackage::getUserId, userId)
                .orderByDesc(DownloadPackage::getCreateTime);
        
        return downloadPackageMapper.selectList(wrapper);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void cleanupExpiredPackages() {
        LocalDateTime now = LocalDateTime.now();
        
        LambdaQueryWrapper<DownloadPackage> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(DownloadPackage::getExpireTime, now)
                .eq(DownloadPackage::getStatus, 1);
        
        List<DownloadPackage> expiredPackages = downloadPackageMapper.selectList(wrapper);
        
        for (DownloadPackage pkg : expiredPackages) {
            pkg.setStatus(0);
            downloadPackageMapper.updateById(pkg);
            
            if (pkg.getFileUrl() != null) {
                try {
                    Files.deleteIfExists(Path.of(pkg.getFileUrl()));
                } catch (Exception e) {
                    log.warn("删除过期ZIP文件失败: {}", pkg.getFileUrl(), e);
                }
            }
        }
        
        if (!expiredPackages.isEmpty()) {
            log.info("清理过期下载包 {} 个", expiredPackages.size());
        }
    }
}
