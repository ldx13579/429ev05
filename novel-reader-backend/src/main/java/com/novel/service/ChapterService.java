package com.novel.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.dto.ChapterDTO;
import com.novel.entity.Chapter;
import com.novel.entity.Novel;
import com.novel.enums.ChapterStatusEnum;
import com.novel.enums.NovelStatusEnum;
import com.novel.exception.BusinessException;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.NovelMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChapterService {
    
    private final ChapterMapper chapterMapper;
    private final NovelMapper novelMapper;
    private final Scheduler scheduler;
    
    private static final Pattern CHAPTER_PATTERN = Pattern.compile("^\\s*第[一二三四五六七八九十零〇百千万亿\\d]+[章回节卷集]\\s*.{0,50}\\s*$", Pattern.MULTILINE);
    
    @Transactional(rollbackFor = Exception.class)
    public Long createChapter(ChapterDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        Novel novel = novelMapper.selectById(dto.getNovelId());
        
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限操作此小说");
        }
        
        Integer maxChapterNum = getMaxChapterNum(dto.getNovelId());
        
        Chapter chapter = new Chapter();
        BeanUtils.copyProperties(dto, chapter);
        chapter.setChapterNum(maxChapterNum + 1);
        chapter.setWordCount(dto.getContent() != null ? dto.getContent().length() : 0);
        chapter.setStatus(dto.getStatus() != null ? dto.getStatus() : ChapterStatusEnum.DRAFT.getCode());
        chapter.setIsVip(dto.getIsVip() != null ? dto.getIsVip() : 0);
        chapter.setClickCount(0L);
        chapter.setDeleted(0);
        
        if (dto.getScheduledTime() != null) {
            chapter.setStatus(ChapterStatusEnum.PENDING.getCode());
            scheduleChapterPublish(chapter);
        }
        
        chapterMapper.insert(chapter);
        
        updateNovelChapterInfo(dto.getNovelId(), chapter);
        
        log.info("创建章节成功: 小说ID={}, 章节名={}", dto.getNovelId(), chapter.getChapterName());
        return chapter.getId();
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void updateChapter(ChapterDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        Chapter chapter = chapterMapper.selectById(dto.getId());
        
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }
        
        Novel novel = novelMapper.selectById(chapter.getNovelId());
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限修改此章节");
        }
        
        if (ChapterStatusEnum.PENDING.getCode().equals(chapter.getStatus())) {
            removeScheduledTask(chapter.getId());
        }
        
        BeanUtils.copyProperties(dto, chapter);
        if (dto.getContent() != null) {
            chapter.setWordCount(dto.getContent().length());
        }
        
        if (dto.getScheduledTime() != null && ChapterStatusEnum.DRAFT.getCode().equals(chapter.getStatus())) {
            chapter.setStatus(ChapterStatusEnum.PENDING.getCode());
            scheduleChapterPublish(chapter);
        }
        
        chapterMapper.updateById(chapter);
        
        if (ChapterStatusEnum.PUBLISHED.getCode().equals(chapter.getStatus())) {
            updateNovelChapterInfo(chapter.getNovelId(), chapter);
        }
        
        log.info("更新章节成功: {}", chapter.getChapterName());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void deleteChapter(Long chapterId) {
        Long userId = SecurityUtil.getCurrentUserId();
        Chapter chapter = chapterMapper.selectById(chapterId);
        
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }
        
        Novel novel = novelMapper.selectById(chapter.getNovelId());
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限删除此章节");
        }
        
        if (ChapterStatusEnum.PENDING.getCode().equals(chapter.getStatus())) {
            removeScheduledTask(chapterId);
        }
        
        chapterMapper.deleteById(chapterId);
        
        log.info("删除章节成功: {}", chapterId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void publishChapter(Long chapterId) {
        Long userId = SecurityUtil.getCurrentUserId();
        Chapter chapter = chapterMapper.selectById(chapterId);
        
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }
        
        Novel novel = novelMapper.selectById(chapter.getNovelId());
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限发布此章节");
        }
        
        if (!ChapterStatusEnum.DRAFT.getCode().equals(chapter.getStatus()) && 
            !ChapterStatusEnum.PENDING.getCode().equals(chapter.getStatus())) {
            throw new BusinessException("该章节状态不允许发布");
        }
        
        chapter.setStatus(ChapterStatusEnum.PUBLISHED.getCode());
        chapter.setPublishTime(LocalDateTime.now());
        chapterMapper.updateById(chapter);
        
        updateNovelChapterInfo(chapter.getNovelId(), chapter);
        
        log.info("发布章节成功: {}", chapter.getChapterName());
    }
    
    public Chapter getChapterDetail(Long chapterId) {
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }
        
        if (!ChapterStatusEnum.PUBLISHED.getCode().equals(chapter.getStatus()) && !SecurityUtil.isAdmin()) {
            Novel novel = novelMapper.selectById(chapter.getNovelId());
            if (novel == null || !novel.getAuthorId().equals(SecurityUtil.getCurrentUserId())) {
                throw new BusinessException("章节不存在");
            }
        }
        
        return chapter;
    }
    
    public Chapter getChapterByNum(Long novelId, Integer chapterNum) {
        Chapter chapter = chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getChapterNum, chapterNum)
                        .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode())
        );
        
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }
        
        return chapter;
    }
    
    public List<Chapter> getChapterList(Long novelId, Integer status) {
        LambdaQueryWrapper<Chapter> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Chapter::getNovelId, novelId);
        
        if (status != null) {
            wrapper.eq(Chapter::getStatus, status);
        } else {
            wrapper.in(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode());
        }
        
        wrapper.orderByAsc(Chapter::getChapterNum);
        return chapterMapper.selectList(wrapper);
    }
    
    public Chapter getPreviousChapter(Long novelId, Integer currentChapterNum) {
        return chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode())
                        .lt(Chapter::getChapterNum, currentChapterNum)
                        .orderByDesc(Chapter::getChapterNum)
                        .last("LIMIT 1")
        );
    }
    
    public Chapter getNextChapter(Long novelId, Integer currentChapterNum) {
        return chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode())
                        .gt(Chapter::getChapterNum, currentChapterNum)
                        .orderByAsc(Chapter::getChapterNum)
                        .last("LIMIT 1")
        );
    }
    
    @Transactional(rollbackFor = Exception.class)
    public List<Long> batchImportTxt(Long novelId, MultipartFile file) throws IOException {
        Long userId = SecurityUtil.getCurrentUserId();
        Novel novel = novelMapper.selectById(novelId);
        
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        if (!novel.getAuthorId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限操作此小说");
        }
        
        String content = readFileContent(file);
        List<ChapterInfo> chapterInfos = parseChapters(content);
        
        if (CollUtil.isEmpty(chapterInfos)) {
            throw new BusinessException("未能识别到章节，请检查文件格式");
        }
        
        Integer maxChapterNum = getMaxChapterNum(novelId);
        
        List<Long> chapterIds = new ArrayList<>();
        Chapter lastChapter = null;
        
        for (int i = 0; i < chapterInfos.size(); i++) {
            ChapterInfo info = chapterInfos.get(i);
            Chapter chapter = new Chapter();
            chapter.setNovelId(novelId);
            chapter.setChapterNum(maxChapterNum + i + 1);
            chapter.setChapterName(info.title);
            chapter.setContent(info.content);
            chapter.setWordCount(info.content.length());
            chapter.setStatus(ChapterStatusEnum.DRAFT.getCode());
            chapter.setIsVip(0);
            chapter.setClickCount(0L);
            chapter.setDeleted(0);
            
            chapterMapper.insert(chapter);
            chapterIds.add(chapter.getId());
            lastChapter = chapter;
        }
        
        if (lastChapter != null) {
            updateNovelChapterInfo(novelId, lastChapter);
        }
        
        log.info("批量导入章节成功: 小说ID={}, 章节数={}", novelId, chapterInfos.size());
        return chapterIds;
    }
    
    private String readFileContent(MultipartFile file) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }
    
    private List<ChapterInfo> parseChapters(String content) {
        List<ChapterInfo> chapters = new ArrayList<>();
        List<Integer> chapterPositions = new ArrayList<>();
        List<String> chapterTitles = new ArrayList<>();
        
        Matcher matcher = CHAPTER_PATTERN.matcher(content);
        while (matcher.find()) {
            chapterPositions.add(matcher.start());
            chapterTitles.add(matcher.group().trim());
        }
        
        if (chapterPositions.isEmpty()) {
            return chapters;
        }
        
        for (int i = 0; i < chapterPositions.size(); i++) {
            int start = chapterPositions.get(i);
            int end = (i < chapterPositions.size() - 1) ? chapterPositions.get(i + 1) : content.length();
            
            String chapterContent = content.substring(start, end);
            String title = chapterTitles.get(i);
            
            int titleEnd = chapterContent.indexOf("\n");
            if (titleEnd > 0) {
                chapterContent = chapterContent.substring(titleEnd + 1);
            }
            
            chapterContent = chapterContent.trim();
            
            if (!chapterContent.isEmpty()) {
                chapters.add(new ChapterInfo(title, chapterContent));
            }
        }
        
        return chapters;
    }
    
    private void scheduleChapterPublish(Chapter chapter) {
        if (chapter.getScheduledTime() == null) {
            return;
        }
        
        try {
            JobDetail jobDetail = JobBuilder.newJob(PublishChapterJob.class)
                    .withIdentity("publish-chapter-" + chapter.getId(), "chapter-jobs")
                    .usingJobData("chapterId", chapter.getId())
                    .build();
            
            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity("publish-trigger-" + chapter.getId(), "chapter-triggers")
                    .startAt(Date.from(chapter.getScheduledTime().atZone(ZoneId.systemDefault()).toInstant()))
                    .withSchedule(SimpleScheduleBuilder.simpleSchedule().withMisfireHandlingInstructionFireNow())
                    .build();
            
            scheduler.scheduleJob(jobDetail, trigger);
            log.info("章节定时发布任务已创建: chapterId={}, scheduledTime={}", chapter.getId(), chapter.getScheduledTime());
        } catch (SchedulerException e) {
            log.error("创建定时任务失败", e);
            throw new BusinessException("创建定时任务失败");
        }
    }
    
    private void updateNovelChapterInfo(Long novelId, Chapter chapter) {
        Novel novel = novelMapper.selectById(novelId);
        if (novel != null) {
            LambdaQueryWrapper<Chapter> countWrapper = new LambdaQueryWrapper<>();
            countWrapper.eq(Chapter::getNovelId, novelId)
                    .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode());
            int chapterCount = Math.toIntExact(chapterMapper.selectCount(countWrapper));
            
            LambdaQueryWrapper<Chapter> sumWrapper = new LambdaQueryWrapper<>();
            sumWrapper.select(Chapter::getWordCount)
                    .eq(Chapter::getNovelId, novelId)
                    .eq(Chapter::getStatus, ChapterStatusEnum.PUBLISHED.getCode());
            List<Chapter> chapters = chapterMapper.selectList(sumWrapper);
            int totalWords = chapters.stream().mapToInt(Chapter::getWordCount).sum();
            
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
    }
    
    private Integer getMaxChapterNum(Long novelId) {
        Chapter maxChapter = chapterMapper.selectOne(
                new LambdaQueryWrapper<Chapter>()
                        .eq(Chapter::getNovelId, novelId)
                        .orderByDesc(Chapter::getChapterNum)
                        .last("LIMIT 1")
        );
        return maxChapter != null ? maxChapter.getChapterNum() : 0;
    }
    
    private void removeScheduledTask(Long chapterId) {
        try {
            JobKey jobKey = JobKey.jobKey("publish-chapter-" + chapterId, "chapter-jobs");
            TriggerKey triggerKey = TriggerKey.triggerKey("publish-trigger-" + chapterId, "chapter-triggers");
            
            if (scheduler.checkExists(triggerKey)) {
                scheduler.unscheduleJob(triggerKey);
            }
            
            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey);
            }
            
            log.info("移除章节定时发布任务: chapterId={}", chapterId);
        } catch (SchedulerException e) {
            log.error("移除定时任务失败: chapterId={}", chapterId, e);
            throw new BusinessException("移除定时任务失败");
        }
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class ChapterInfo {
        private String title;
        private String content;
    }
}
