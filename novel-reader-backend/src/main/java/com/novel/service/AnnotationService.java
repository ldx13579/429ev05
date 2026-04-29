package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.entity.Annotation;
import com.novel.exception.BusinessException;
import com.novel.mapper.AnnotationMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnnotationService {
    
    private final AnnotationMapper annotationMapper;
    
    @Transactional(rollbackFor = Exception.class)
    public Long createAnnotation(Annotation annotation) {
        Long userId = SecurityUtil.getCurrentUserId();
        annotation.setUserId(userId);
        annotation.setDeleted(0);
        
        annotationMapper.insert(annotation);
        
        log.info("创建批注成功: userId={}, chapterId={}", userId, annotation.getChapterId());
        return annotation.getId();
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void updateAnnotation(Annotation annotation) {
        Long userId = SecurityUtil.getCurrentUserId();
        Annotation existing = annotationMapper.selectById(annotation.getId());
        
        if (existing == null) {
            throw new BusinessException("批注不存在");
        }
        
        if (!existing.getUserId().equals(userId)) {
            throw new BusinessException("无权限修改此批注");
        }
        
        annotationMapper.updateById(annotation);
        
        log.info("更新批注成功: annotationId={}", annotation.getId());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnnotation(Long annotationId) {
        Long userId = SecurityUtil.getCurrentUserId();
        Annotation annotation = annotationMapper.selectById(annotationId);
        
        if (annotation == null) {
            throw new BusinessException("批注不存在");
        }
        
        if (!annotation.getUserId().equals(userId)) {
            throw new BusinessException("无权限删除此批注");
        }
        
        annotationMapper.deleteById(annotationId);
        
        log.info("删除批注成功: annotationId={}", annotationId);
    }
    
    public List<Annotation> getChapterAnnotations(Long novelId, Long chapterId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return List.of();
        }
        
        LambdaQueryWrapper<Annotation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Annotation::getUserId, userId)
                .eq(Annotation::getNovelId, novelId)
                .eq(Annotation::getChapterId, chapterId)
                .orderByAsc(Annotation::getStartIndex);
        
        return annotationMapper.selectList(wrapper);
    }
    
    public List<Annotation> getNovelAnnotations(Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            return List.of();
        }
        
        LambdaQueryWrapper<Annotation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Annotation::getUserId, userId)
                .eq(Annotation::getNovelId, novelId)
                .orderByAsc(Annotation::getChapterId)
                .orderByAsc(Annotation::getStartIndex);
        
        return annotationMapper.selectList(wrapper);
    }
}
