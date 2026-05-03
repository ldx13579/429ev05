package com.novel.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.entity.Chapter;
import com.novel.entity.ChapterPurchase;
import com.novel.entity.Novel;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.ChapterPurchaseMapper;
import com.novel.mapper.NovelMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChapterPurchaseService {
    
    private final ChapterMapper chapterMapper;
    private final ChapterPurchaseMapper chapterPurchaseMapper;
    private final NovelMapper novelMapper;
    
    private static final int DEFAULT_PREVIEW_RATIO = 30;
    
    public String getChapterContentForRead(Long chapterId) {
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            return null;
        }
        
        if (chapter.getIsPaid() == null || chapter.getIsPaid() == 0) {
            return chapter.getContent();
        }
        
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return getPreviewContent(chapter);
        }
        
        ChapterPurchase purchase = chapterPurchaseMapper.selectOne(
                new LambdaQueryWrapper<ChapterPurchase>()
                        .eq(ChapterPurchase::getUserId, userId)
                        .eq(ChapterPurchase::getChapterId, chapterId)
                        .eq(ChapterPurchase::getStatus, 1)
        );
        
        if (purchase != null) {
            return chapter.getContent();
        }
        
        return getPreviewContent(chapter);
    }
    
    public boolean hasPurchased(Long chapterId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return false;
        }
        
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null || chapter.getIsPaid() == null || chapter.getIsPaid() == 0) {
            return true;
        }
        
        ChapterPurchase purchase = chapterPurchaseMapper.selectOne(
                new LambdaQueryWrapper<ChapterPurchase>()
                        .eq(ChapterPurchase::getUserId, userId)
                        .eq(ChapterPurchase::getChapterId, chapterId)
                        .eq(ChapterPurchase::getStatus, 1)
        );
        
        return purchase != null;
    }
    
    private String getPreviewContent(Chapter chapter) {
        String content = chapter.getContent();
        if (content == null || content.isEmpty()) {
            return content;
        }
        
        int previewRatio = chapter.getPreviewRatio();
        if (previewRatio == null || previewRatio <= 0 || previewRatio >= 100) {
            previewRatio = DEFAULT_PREVIEW_RATIO;
        }
        
        int previewLength = (int) (content.length() * previewRatio / 100.0);
        if (previewLength <= 0) {
            previewLength = Math.min(content.length(), 100);
        }
        
        String preview = content.substring(0, previewLength);
        return preview + "\n\n【本章为付费章节，试读结束，购买后可阅读完整内容】";
    }
    
    @Transactional(rollbackFor = Exception.class)
    public ChapterPurchase purchaseChapter(Long chapterId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            throw new RuntimeException("章节不存在");
        }
        
        if (chapter.getIsPaid() == null || chapter.getIsPaid() == 0) {
            throw new RuntimeException("该章节为免费章节");
        }
        
        ChapterPurchase existingPurchase = chapterPurchaseMapper.selectOne(
                new LambdaQueryWrapper<ChapterPurchase>()
                        .eq(ChapterPurchase::getUserId, userId)
                        .eq(ChapterPurchase::getChapterId, chapterId)
                        .eq(ChapterPurchase::getStatus, 1)
        );
        if (existingPurchase != null) {
            throw new RuntimeException("您已购买该章节");
        }
        
        BigDecimal price = chapter.getPrice();
        if (price == null) {
            Novel novel = novelMapper.selectById(chapter.getNovelId());
            if (novel != null && novel.getPrice() != null) {
                price = novel.getPrice();
            } else {
                price = new BigDecimal("100");
            }
        }
        
        ChapterPurchase purchase = new ChapterPurchase();
        purchase.setUserId(userId);
        purchase.setNovelId(chapter.getNovelId());
        purchase.setChapterId(chapterId);
        purchase.setChapterNum(chapter.getChapterNum());
        purchase.setPrice(price);
        purchase.setStatus(1);
        purchase.setTransactionId("TXN" + IdUtil.getSnowflakeNextIdStr());
        
        chapterPurchaseMapper.insert(purchase);
        
        log.info("用户 {} 购买章节 {}, 价格: {}", userId, chapterId, price);
        
        return purchase;
    }
    
    public List<ChapterPurchase> getUserPurchases(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return List.of();
        }
        
        LambdaQueryWrapper<ChapterPurchase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChapterPurchase::getUserId, userId);
        if (novelId != null) {
            wrapper.eq(ChapterPurchase::getNovelId, novelId);
        }
        wrapper.eq(ChapterPurchase::getStatus, 1)
                .orderByDesc(ChapterPurchase::getCreateTime);
        
        return chapterPurchaseMapper.selectList(wrapper);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public Chapter setChapterPaid(Long chapterId, BigDecimal price, Integer previewRatio) {
        Long userId = SecurityUtil.getCurrentUserId();
        Chapter chapter = chapterMapper.selectById(chapterId);
        
        if (chapter == null) {
            throw new RuntimeException("章节不存在");
        }
        
        Novel novel = novelMapper.selectById(chapter.getNovelId());
        if (novel == null) {
            throw new RuntimeException("小说不存在");
        }
        
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new RuntimeException("无权限操作此章节");
        }
        
        chapter.setIsPaid(1);
        chapter.setPrice(price != null ? price : novel.getPrice());
        chapter.setPreviewRatio(previewRatio != null ? previewRatio : DEFAULT_PREVIEW_RATIO);
        
        chapterMapper.updateById(chapter);
        
        return chapter;
    }
    
    @Transactional(rollbackFor = Exception.class)
    public Chapter setChapterFree(Long chapterId) {
        Long userId = SecurityUtil.getCurrentUserId();
        Chapter chapter = chapterMapper.selectById(chapterId);
        
        if (chapter == null) {
            throw new RuntimeException("章节不存在");
        }
        
        Novel novel = novelMapper.selectById(chapter.getNovelId());
        if (novel == null) {
            throw new RuntimeException("小说不存在");
        }
        
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new RuntimeException("无权限操作此章节");
        }
        
        chapter.setIsPaid(0);
        chapter.setPrice(null);
        
        chapterMapper.updateById(chapter);
        
        return chapter;
    }
}
