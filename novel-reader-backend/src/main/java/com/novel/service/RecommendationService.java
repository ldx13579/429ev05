package com.novel.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.entity.Novel;
import com.novel.entity.ReadingHistory;
import com.novel.entity.UserCollection;
import com.novel.enums.NovelStatusEnum;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.ReadingHistoryMapper;
import com.novel.mapper.UserCollectionMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationService {
    
    private final NovelMapper novelMapper;
    private final ReadingHistoryMapper readingHistoryMapper;
    private final UserCollectionMapper userCollectionMapper;
    
    public List<Novel> guessYouLike(Integer limit) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        if (userId == null) {
            return getHotNovels(limit);
        }
        
        Set<Long> candidateIds = new HashSet<>();
        
        List<ReadingHistory> histories = readingHistoryMapper.selectList(
                new LambdaQueryWrapper<ReadingHistory>()
                        .eq(ReadingHistory::getUserId, userId)
                        .orderByDesc(ReadingHistory::getLastReadTime)
                        .last("LIMIT 20")
        );
        
        Set<Long> historyNovelIds = histories.stream()
                .map(ReadingHistory::getNovelId)
                .collect(Collectors.toSet());
        
        candidateIds.addAll(historyNovelIds);
        
        List<UserCollection> collections = userCollectionMapper.selectList(
                new LambdaQueryWrapper<UserCollection>()
                        .eq(UserCollection::getUserId, userId)
                        .orderByDesc(UserCollection::getCreateTime)
                        .last("LIMIT 20")
        );
        
        Set<Long> collectNovelIds = collections.stream()
                .map(UserCollection::getNovelId)
                .collect(Collectors.toSet());
        
        candidateIds.addAll(collectNovelIds);
        
        List<Novel> userNovels = novelMapper.selectBatchIds(new ArrayList<>(candidateIds));
        
        Set<Long> categoryIds = userNovels.stream()
                .map(Novel::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        
        Set<Long> excludedIds = new HashSet<>(candidateIds);
        
        List<Novel> recommendations = new ArrayList<>();
        
        if (CollUtil.isNotEmpty(categoryIds)) {
            LambdaQueryWrapper<Novel> categoryWrapper = new LambdaQueryWrapper<>();
            categoryWrapper.in(Novel::getCategoryId, categoryIds)
                    .in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                    .notIn(Novel::getId, excludedIds)
                    .orderByDesc(Novel::getClickCount)
                    .last("LIMIT " + limit);
            
            recommendations = novelMapper.selectList(categoryWrapper);
        }
        
        if (recommendations.size() < limit) {
            int remaining = limit - recommendations.size();
            LambdaQueryWrapper<Novel> hotWrapper = new LambdaQueryWrapper<>();
            hotWrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                    .notIn(Novel::getId, excludedIds)
                    .orderByDesc(Novel::getClickCount)
                    .last("LIMIT " + remaining);
            
            List<Novel> hotNovels = novelMapper.selectList(hotWrapper);
            recommendations.addAll(hotNovels);
        }
        
        return recommendations;
    }
    
    public List<Novel> getHotNovels(Integer limit) {
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .orderByDesc(Novel::getClickCount)
                .last("LIMIT " + limit);
        
        return novelMapper.selectList(wrapper);
    }
    
    public List<Novel> getNewNovels(Integer limit) {
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .orderByDesc(Novel::getCreateTime)
                .last("LIMIT " + limit);
        
        return novelMapper.selectList(wrapper);
    }
    
    public List<Novel> getRecommendByCategory(Long categoryId, Integer limit) {
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Novel::getCategoryId, categoryId)
                .in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .orderByDesc(Novel::getClickCount)
                .last("LIMIT " + limit);
        
        return novelMapper.selectList(wrapper);
    }
    
    public List<Novel> getSimilarNovels(Long novelId, Integer limit) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            return List.of();
        }
        
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Novel::getCategoryId, novel.getCategoryId())
                .in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .ne(Novel::getId, novelId)
                .orderByDesc(Novel::getClickCount)
                .last("LIMIT " + limit);
        
        return novelMapper.selectList(wrapper);
    }
}
