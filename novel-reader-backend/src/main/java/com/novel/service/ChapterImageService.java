package com.novel.service;

import cn.hutool.core.util.IdUtil;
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
        
        if (chapter.getIsPaid() != null && chapter.getIsPaid() == 1) {
            if (!chapterPurchaseService.hasPurchased(chapterId)) {
                String previewContent = chapterPurchaseService.getChapterContentForRead(chapterId);
                return generateImageFromText(previewContent, userId, chapterId, chapter.getNovelId());
            }
        }
        
        String content = chapter.getContent();
        if (content == null || content.isEmpty()) {
            content = "本章暂无内容";
        }
        
        ScreenshotTrace trace = createTraceRecord(userId, chapterId, chapter.getNovelId());
        
        return generateImageFromText(content, userId, chapterId, chapter.getNovelId());
    }
    
    public String generateChapterImageBase64(Long chapterId) throws IOException {
        byte[] imageBytes = generateChapterImage(chapterId);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
    }
    
    private ScreenshotTrace createTraceRecord(Long userId, Long chapterId, Long novelId) {
        String traceId = IdUtil.getSnowflakeNextIdStr();
        String watermarkInfo = generateWatermarkInfo(userId, traceId);
        
        ScreenshotTrace trace = new ScreenshotTrace();
        trace.setUserId(userId);
        trace.setNovelId(novelId);
        trace.setChapterId(chapterId);
        trace.setTraceId(traceId);
        trace.setWatermarkInfo(watermarkInfo);
        trace.setReportCount(0);
        trace.setStatus(1);
        
        screenshotTraceMapper.insert(trace);
        
        log.info("创建图片章节追踪记录: userId={}, chapterId={}, traceId={}", userId, chapterId, traceId);
        
        return trace;
    }
    
    private String generateWatermarkInfo(Long userId, String traceId) {
        return "UID:" + userId + "_TID:" + traceId;
    }
    
    private byte[] generateImageFromText(String content, Long userId, Long chapterId, Long novelId) throws IOException {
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
        
        drawWatermark(g2d, IMAGE_WIDTH, imageHeight, userId);
        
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
    
    private void drawWatermark(Graphics2D g2d, int width, int height, Long userId) {
        String watermarkText = "UID:" + userId;
        
        AlphaComposite alphaComposite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.08f);
        g2d.setComposite(alphaComposite);
        
        g2d.setColor(Color.GRAY);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        
        int stepX = 150;
        int stepY = 80;
        
        for (int y = 0; y < height; y += stepY) {
            int offset = (y / stepY % 2) == 0 ? 0 : stepX / 2;
            for (int x = offset; x < width; x += stepX) {
                double radians = Math.toRadians(-30);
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
