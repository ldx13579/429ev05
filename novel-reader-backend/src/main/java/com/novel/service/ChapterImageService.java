package com.novel.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.novel.entity.Chapter;
import com.novel.entity.Novel;
import com.novel.entity.ScreenshotTrace;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.ScreenshotTraceMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChapterImageService {
    
    private final ChapterMapper chapterMapper;
    private final NovelMapper novelMapper;
    private final ScreenshotTraceMapper screenshotTraceMapper;
    private final ChapterPurchaseService chapterPurchaseService;
    
    @Value("${app.image.temp-dir:./temp/images}")
    private String tempDir;
    
    private static final int IMAGE_WIDTH = 800;
    private static final int LINE_HEIGHT = 30;
    private static final int PADDING = 50;
    private static final int FONT_SIZE = 18;
    
    public byte[] generateChapterImage(Long chapterId) throws IOException {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            throw new RuntimeException("章节不存在");
        }
        
        String traceId = IdUtil.getSnowflakeNextIdStr();
        
        String content;
        if (chapter.getIsPaid() != null && chapter.getIsPaid() == 1) {
            if (!chapterPurchaseService.hasPurchased(chapterId)) {
                content = chapterPurchaseService.getChapterContentForRead(chapterId);
            } else {
                content = chapter.getContent();
                if (content == null || content.isEmpty()) {
                    content = "本章暂无内容";
                }
            }
        } else {
            content = chapter.getContent();
            if (content == null || content.isEmpty()) {
                content = "本章暂无内容";
            }
        }
        
        byte[] imageBytes = generateImageFromText(content, userId, chapterId, chapter.getNovelId(), traceId);
        
        String imageHash = DigestUtil.md5Hex(imageBytes);
        
        createTraceRecord(userId, chapterId, chapter.getNovelId(), traceId, imageHash);
        
        return imageBytes;
    }
    
    public String generateChapterImageBase64(Long chapterId) throws IOException {
        byte[] imageBytes = generateChapterImage(chapterId);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
    }
    
    private void createTraceRecord(Long userId, Long chapterId, Long novelId, String traceId, String imageHash) {
        String watermarkInfo = generateWatermarkInfo(userId, chapterId, traceId);
        
        ScreenshotTrace trace = new ScreenshotTrace();
        trace.setUserId(userId);
        trace.setNovelId(novelId);
        trace.setChapterId(chapterId);
        trace.setTraceId(traceId);
        trace.setWatermarkInfo(watermarkInfo);
        trace.setImageHash(imageHash);
        trace.setReportCount(0);
        trace.setStatus(1);
        
        screenshotTraceMapper.insert(trace);
        
        log.info("创建图片章节追踪记录: userId={}, chapterId={}, traceId={}, imageHash={}", 
                userId, chapterId, traceId, imageHash);
    }
    
    private String generateWatermarkInfo(Long userId, Long chapterId, String traceId) {
        return "UID:" + userId + "_CID:" + chapterId + "_TID:" + traceId;
    }
    
    private byte[] generateImageFromText(String content, Long userId, Long chapterId, Long novelId, String traceId) throws IOException {
        List<String> lines = wrapText(content, IMAGE_WIDTH - PADDING * 2);
        
        int imageHeight = lines.size() * LINE_HEIGHT + PADDING * 4;
        
        BufferedImage image = new BufferedImage(IMAGE_WIDTH, imageHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, IMAGE_WIDTH, imageHeight);
        
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("微软雅黑", Font.PLAIN, FONT_SIZE));
        
        int y = PADDING + LINE_HEIGHT;
        for (String line : lines) {
            g2d.drawString(line, PADDING, y);
            y += LINE_HEIGHT;
        }
        
        drawWatermark(g2d, IMAGE_WIDTH, imageHeight, userId, chapterId, traceId);
        
        g2d.dispose();
        
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        
        return baos.toByteArray();
    }
    
    private List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        
        BufferedImage tempImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = tempImage.createGraphics();
        g2d.setFont(new Font("微软雅黑", Font.PLAIN, FONT_SIZE));
        FontMetrics fm = g2d.getFontMetrics();
        
        String[] paragraphs = text.split("\n");
        
        for (String paragraph : paragraphs) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            
            StringBuilder currentLine = new StringBuilder();
            for (char c : paragraph.toCharArray()) {
                if (fm.stringWidth(currentLine.toString() + c) <= maxWidth) {
                    currentLine.append(c);
                } else {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder().append(c);
                }
            }
            if (currentLine.length() > 0) {
                lines.add(currentLine.toString());
            }
        }
        
        g2d.dispose();
        
        return lines;
    }
    
    private void drawWatermark(Graphics2D g2d, int width, int height, Long userId, Long chapterId, String traceId) {
        String shortTraceId = traceId.length() > 8 ? traceId.substring(traceId.length() - 8) : traceId;
        String watermarkText = "U:" + userId + "_C:" + chapterId + "_T:" + shortTraceId;
        
        AlphaComposite alphaComposite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.07f);
        g2d.setComposite(alphaComposite);
        
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.setFont(new Font("Consolas", Font.BOLD, 11));
        
        int stepX = 200;
        int stepY = 100;
        
        for (int y = 0; y < height; y += stepY) {
            int offset = (y / stepY % 2) == 0 ? 0 : stepX / 2;
            for (int x = offset; x < width; x += stepX) {
                double radians = Math.toRadians(-25);
                g2d.rotate(radians, x, y);
                g2d.drawString(watermarkText, x, y);
                g2d.rotate(-radians, x, y);
            }
        }
        
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }
    
    public ScreenshotTrace reportScreenshot(String imageHash, String reason) {
        if (imageHash == null || imageHash.isEmpty()) {
            throw new RuntimeException("图片哈希不能为空");
        }
        
        List<ScreenshotTrace> traces = screenshotTraceMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ScreenshotTrace>()
                        .eq(ScreenshotTrace::getImageHash, imageHash)
                        .eq(ScreenshotTrace::getStatus, 1)
        );
        
        if (traces.isEmpty()) {
            throw new RuntimeException("未找到对应的追踪记录");
        }
        
        ScreenshotTrace trace = traces.get(0);
        trace.setReportCount(trace.getReportCount() + 1);
        screenshotTraceMapper.updateById(trace);
        
        log.warn("截图举报: traceId={}, userId={}, reportCount={}", 
                trace.getTraceId(), trace.getUserId(), trace.getReportCount());
        
        return trace;
    }
}
