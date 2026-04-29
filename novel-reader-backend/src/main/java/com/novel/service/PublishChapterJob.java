package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.entity.Chapter;
import com.novel.entity.Novel;
import com.novel.enums.ChapterStatusEnum;
import com.novel.enums.NovelStatusEnum;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.NovelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class PublishChapterJob implements Job {
    
    private final ChapterMapper chapterMapper;
    private final NovelMapper novelMapper;
    
    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        Long chapterId = context.getJobDetail().getJobDataMap().getLong("chapterId");
        
        try {
            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter == null) {
                log.warn("定时发布章节失败，章节不存在: chapterId={}", chapterId);
                return;
            }
            
            if (!ChapterStatusEnum.PENDING.getCode().equals(chapter.getStatus())) {
                log.warn("章节状态不符合发布条件: chapterId={}, status={}", chapterId, chapter.getStatus());
                return;
            }
            
            chapter.setStatus(ChapterStatusEnum.PUBLISHED.getCode());
            chapter.setPublishTime(LocalDateTime.now());
            chapterMapper.updateById(chapter);
            
            Novel novel = novelMapper.selectById(chapter.getNovelId());
            if (novel != null) {
                LambdaQueryWrapper<Chapter> countWrapper = new LambdaQueryWrapper<>();
                countWrapper.eq(Chapter::getNovelId, chapter.getNovelId())
                        .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode());
                int chapterCount = Math.toIntExact(chapterMapper.selectCount(countWrapper));
                
                LambdaQueryWrapper<Chapter> sumWrapper = new LambdaQueryWrapper<>();
                sumWrapper.select(Chapter::getWordCount)
                        .eq(Chapter::getNovelId, chapter.getNovelId())
                        .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode());
                int totalWords = chapterMapper.selectList(sumWrapper).stream()
                        .mapToInt(Chapter::getWordCount)
                        .sum();
                
                novel.setChapterCount(chapterCount);
                novel.setWordCount(totalWords);
                novel.setLastUpdateTime(LocalDateTime.now());
                novel.setLastChapterName(chapter.getChapterName());
                
                if (NovelStatusEnum.DRAFT.getCode().equals(novel.getStatus()) || 
                    NovelStatusEnum.REVIEWING.getCode().equals(novel.getStatus())) {
                    novel.setStatus(NovelStatusEnum.SERIALIZING.getCode());
                }
                
                novelMapper.updateById(novel);
            }
            
            log.info("定时发布章节成功: chapterId={}", chapterId);
        } catch (Exception e) {
            log.error("定时发布章节失败: chapterId={}", chapterId, e);
            throw new JobExecutionException(e);
        }
    }
}
