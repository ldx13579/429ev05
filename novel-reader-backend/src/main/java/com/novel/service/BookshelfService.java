package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.entity.Novel;
import com.novel.entity.ReadingHistory;
import com.novel.entity.UserCollection;
import com.novel.entity.UserSubscription;
import com.novel.exception.BusinessException;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.ReadingHistoryMapper;
import com.novel.mapper.UserCollectionMapper;
import com.novel.mapper.UserSubscriptionMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookshelfService {
    
    private final UserCollectionMapper collectionMapper;
    private final UserSubscriptionMapper subscriptionMapper;
    private final ReadingHistoryMapper readingHistoryMapper;
    private final NovelMapper novelMapper;
    
    @Transactional(rollbackFor = Exception.class)
    public void addCollection(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        LambdaQueryWrapper<UserCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCollection::getUserId, userId).eq(UserCollection::getNovelId, novelId);
        if (collectionMapper.exists(wrapper)) {
            throw new BusinessException("已收藏该小说");
        }
        
        UserCollection collection = new UserCollection();
        collection.setUserId(userId);
        collection.setNovelId(novelId);
        collection.setDeleted(0);
        collectionMapper.insert(collection);
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel != null) {
            novel.setCollectCount(novel.getCollectCount() + 1);
            novelMapper.updateById(novel);
        }
        
        log.info("用户 {} 收藏小说 {}", userId, novelId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void removeCollection(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        LambdaQueryWrapper<UserCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCollection::getUserId, userId).eq(UserCollection::getNovelId, novelId);
        UserCollection collection = collectionMapper.selectOne(wrapper);
        
        if (collection != null) {
            collectionMapper.deleteById(collection.getId());
            
            Novel novel = novelMapper.selectById(novelId);
            if (novel != null && novel.getCollectCount() > 0) {
                novel.setCollectCount(novel.getCollectCount() - 1);
                novelMapper.updateById(novel);
            }
        }
        
        log.info("用户 {} 取消收藏小说 {}", userId, novelId);
    }
    
    public boolean isCollected(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return false;
        }
        LambdaQueryWrapper<UserCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCollection::getUserId, userId).eq(UserCollection::getNovelId, novelId);
        return collectionMapper.exists(wrapper);
    }
    
    public PageResult<Novel> getCollectionList(Integer current, Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        Page<UserCollection> collectionPage = new Page<>(current, size);
        LambdaQueryWrapper<UserCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCollection::getUserId, userId).orderByDesc(UserCollection::getCreateTime);
        collectionMapper.selectPage(collectionPage, wrapper);
        
        List<Long> novelIds = collectionPage.getRecords().stream()
                .map(UserCollection::getNovelId)
                .collect(Collectors.toList());
        
        List<Novel> novels = List.of();
        if (!novelIds.isEmpty()) {
            novels = novelMapper.selectBatchIds(novelIds);
        }
        
        return PageResult.of(novels, collectionPage.getTotal(), collectionPage.getCurrent(), collectionPage.getSize());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void addSubscription(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        LambdaQueryWrapper<UserSubscription> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserSubscription::getUserId, userId).eq(UserSubscription::getNovelId, novelId);
        if (subscriptionMapper.exists(wrapper)) {
            throw new BusinessException("已订阅该小说");
        }
        
        UserSubscription subscription = new UserSubscription();
        subscription.setUserId(userId);
        subscription.setNovelId(novelId);
        subscription.setSubscribeTime(LocalDateTime.now());
        subscription.setStatus(1);
        subscription.setDeleted(0);
        subscriptionMapper.insert(subscription);
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel != null) {
            novel.setSubscribeCount(novel.getSubscribeCount() + 1);
            novelMapper.updateById(novel);
        }
        
        log.info("用户 {} 订阅小说 {}", userId, novelId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void removeSubscription(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        LambdaQueryWrapper<UserSubscription> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserSubscription::getUserId, userId).eq(UserSubscription::getNovelId, novelId);
        UserSubscription subscription = subscriptionMapper.selectOne(wrapper);
        
        if (subscription != null) {
            subscriptionMapper.deleteById(subscription.getId());
            
            Novel novel = novelMapper.selectById(novelId);
            if (novel != null && novel.getSubscribeCount() > 0) {
                novel.setSubscribeCount(novel.getSubscribeCount() - 1);
                novelMapper.updateById(novel);
            }
        }
        
        log.info("用户 {} 取消订阅小说 {}", userId, novelId);
    }
    
    public PageResult<Novel> getSubscriptionList(Integer current, Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        Page<UserSubscription> subscriptionPage = new Page<>(current, size);
        LambdaQueryWrapper<UserSubscription> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserSubscription::getUserId, userId)
                .eq(UserSubscription::getStatus, 1)
                .orderByDesc(UserSubscription::getSubscribeTime);
        subscriptionMapper.selectPage(subscriptionPage, wrapper);
        
        List<Long> novelIds = subscriptionPage.getRecords().stream()
                .map(UserSubscription::getNovelId)
                .collect(Collectors.toList());
        
        List<Novel> novels = List.of();
        if (!novelIds.isEmpty()) {
            novels = novelMapper.selectBatchIds(novelIds);
        }
        
        return PageResult.of(novels, subscriptionPage.getTotal(), subscriptionPage.getCurrent(), subscriptionPage.getSize());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void saveReadingHistory(Long novelId, Long chapterId, Integer chapterNum, Integer scrollPosition) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return;
        }
        
        LambdaQueryWrapper<ReadingHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReadingHistory::getUserId, userId).eq(ReadingHistory::getNovelId, novelId);
        ReadingHistory history = readingHistoryMapper.selectOne(wrapper);
        
        if (history == null) {
            history = new ReadingHistory();
            history.setUserId(userId);
            history.setNovelId(novelId);
            history.setChapterId(chapterId);
            history.setChapterNum(chapterNum);
            history.setScrollPosition(scrollPosition);
            history.setLastReadTime(LocalDateTime.now());
            history.setDeleted(0);
            readingHistoryMapper.insert(history);
        } else {
            history.setChapterId(chapterId);
            history.setChapterNum(chapterNum);
            history.setScrollPosition(scrollPosition);
            history.setLastReadTime(LocalDateTime.now());
            readingHistoryMapper.updateById(history);
        }
    }
    
    public ReadingHistory getReadingHistory(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return null;
        }
        
        LambdaQueryWrapper<ReadingHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReadingHistory::getUserId, userId).eq(ReadingHistory::getNovelId, novelId);
        return readingHistoryMapper.selectOne(wrapper);
    }
    
    public PageResult<Novel> getReadingHistoryList(Integer current, Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        
        Page<ReadingHistory> historyPage = new Page<>(current, size);
        LambdaQueryWrapper<ReadingHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReadingHistory::getUserId, userId).orderByDesc(ReadingHistory::getLastReadTime);
        readingHistoryMapper.selectPage(historyPage, wrapper);
        
        List<Long> novelIds = historyPage.getRecords().stream()
                .map(ReadingHistory::getNovelId)
                .collect(Collectors.toList());
        
        List<Novel> novels = List.of();
        if (!novelIds.isEmpty()) {
            novels = novelMapper.selectBatchIds(novelIds);
        }
        
        return PageResult.of(novels, historyPage.getTotal(), historyPage.getCurrent(), historyPage.getSize());
    }
}
