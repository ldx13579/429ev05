package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.dto.NovelDTO;
import com.novel.entity.Category;
import com.novel.entity.Chapter;
import com.novel.entity.Novel;
import com.novel.enums.NovelStatusEnum;
import com.novel.exception.BusinessException;
import com.novel.mapper.CategoryMapper;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.NovelMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NovelService {
    
    private final NovelMapper novelMapper;
    private final CategoryMapper categoryMapper;
    private final ChapterMapper chapterMapper;
    
    @Transactional(rollbackFor = Exception.class)
    public Long createNovel(NovelDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (!SecurityUtil.isAuthor()) {
            throw new BusinessException("无权限发布小说");
        }
        
        Category category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        
        Novel novel = new Novel();
        BeanUtils.copyProperties(dto, novel);
        novel.setAuthorId(userId);
        novel.setCategoryName(category.getCategoryName());
        novel.setStatus(NovelStatusEnum.DRAFT.getCode());
        novel.setWordCount(0);
        novel.setChapterCount(0);
        novel.setClickCount(0L);
        novel.setCollectCount(0L);
        novel.setSubscribeCount(0L);
        novel.setCommentCount(0L);
        novel.setScore(0.0);
        novel.setIsVip(dto.getIsVip() != null ? dto.getIsVip() : 0);
        novel.setDeleted(0);
        
        novelMapper.insert(novel);
        
        log.info("创建小说成功: {}, 作者: {}", novel.getNovelName(), userId);
        return novel.getId();
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void updateNovel(NovelDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        Novel novel = novelMapper.selectById(dto.getId());
        
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限修改此小说");
        }
        
        if (dto.getCategoryId() != null && !dto.getCategoryId().equals(novel.getCategoryId())) {
            Category category = categoryMapper.selectById(dto.getCategoryId());
            if (category == null) {
                throw new BusinessException("分类不存在");
            }
            novel.setCategoryName(category.getCategoryName());
        }
        
        BeanUtils.copyProperties(dto, novel);
        novelMapper.updateById(novel);
        
        log.info("更新小说成功: {}", novel.getNovelName());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void submitReview(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        Novel novel = novelMapper.selectById(novelId);
        
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限操作此小说");
        }
        
        if (!NovelStatusEnum.DRAFT.getCode().equals(novel.getStatus())) {
            throw new BusinessException("只有草稿状态可以提交审核");
        }
        
        novel.setStatus(NovelStatusEnum.REVIEWING.getCode());
        novelMapper.updateById(novel);
        
        log.info("小说 {} 提交审核", novelId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void approveNovel(Long novelId) {
        if (!SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限审核");
        }
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        novel.setStatus(NovelStatusEnum.SERIALIZING.getCode());
        novelMapper.updateById(novel);
        
        log.info("小说 {} 审核通过", novelId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void rejectNovel(Long novelId, String reason) {
        if (!SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限审核");
        }
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        novel.setStatus(NovelStatusEnum.DRAFT.getCode());
        novelMapper.updateById(novel);
        
        log.info("小说 {} 审核拒绝, 原因: {}", novelId, reason);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void updateNovelStatus(Long novelId, Integer status) {
        if (!SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限操作");
        }
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        novel.setStatus(status);
        novelMapper.updateById(novel);
        
        log.info("小说 {} 状态更新为 {}", novelId, status);
    }
    
    public Novel getNovelDetail(Long novelId) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        if (!SecurityUtil.isAdmin() && 
            !NovelStatusEnum.SERIALIZING.getCode().equals(novel.getStatus()) &&
            !NovelStatusEnum.COMPLETED.getCode().equals(novel.getStatus())) {
            throw new BusinessException("小说不存在或已下架");
        }
        
        return novel;
    }
    
    public PageResult<Novel> getNovelList(Integer current, Integer size, Long categoryId, String keyword, Integer status) {
        Page<Novel> page = new Page<>(current, size);
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        
        if (categoryId != null) {
            wrapper.eq(Novel::getCategoryId, categoryId);
        }
        
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(Novel::getNovelName, keyword).or().like(Novel::getDescription, keyword);
        }
        
        if (status != null) {
            wrapper.eq(Novel::getStatus, status);
        } else {
            wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode());
        }
        
        wrapper.orderByDesc(Novel::getLastUpdateTime);
        novelMapper.selectPage(page, wrapper);
        
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
    
    public List<Category> getCategoryList() {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getStatus, 1).orderByAsc(Category::getSort);
        return categoryMapper.selectList(wrapper);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void incrementClick(Long novelId) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel != null) {
            novel.setClickCount(novel.getClickCount() + 1);
            novelMapper.updateById(novel);
        }
    }
}
