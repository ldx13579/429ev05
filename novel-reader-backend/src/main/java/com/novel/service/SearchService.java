package com.novel.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.entity.Novel;
import com.novel.enums.NovelStatusEnum;
import com.novel.mapper.NovelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {
    
    private final NovelMapper novelMapper;
    
    private static final HanyuPinyinOutputFormat PINYIN_FORMAT;
    
    static {
        PINYIN_FORMAT = new HanyuPinyinOutputFormat();
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
    }
    
    public PageResult<Novel> search(String keyword, Long categoryId, String sortBy, Integer page, Integer size) {
        Page<Novel> novelPage = new Page<>(page, size);
        
        LambdaQueryWrapper<Novel> wrapper = Wrappers.lambdaQuery();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode());
        
        if (StrUtil.isNotBlank(keyword)) {
            String likeKeyword = "%" + keyword + "%";
            String startKeyword = keyword + "%";
            
            wrapper.and(w -> w
                    .like(Novel::getNovelName, keyword)
                    .or().like(Novel::getDescription, keyword)
            );
            
            if ("relevance".equals(sortBy) || sortBy == null) {
                wrapper.last("ORDER BY " +
                        "CASE WHEN novel_name LIKE '" + startKeyword.replace("'", "''") + "' THEN 1 " +
                        "WHEN novel_name LIKE '" + likeKeyword.replace("'", "''") + "' THEN 2 " +
                        "WHEN description LIKE '" + likeKeyword.replace("'", "''") + "' THEN 3 " +
                        "ELSE 4 END, " +
                        "click_count DESC");
            }
        }
        
        if (categoryId != null) {
            wrapper.eq(Novel::getCategoryId, categoryId);
        }
        
        if (StrUtil.isNotBlank(sortBy) && !"relevance".equals(sortBy)) {
            if ("click".equals(sortBy)) {
                wrapper.orderByDesc(Novel::getClickCount);
            } else if ("collect".equals(sortBy)) {
                wrapper.orderByDesc(Novel::getCollectCount);
            } else if ("word".equals(sortBy)) {
                wrapper.orderByDesc(Novel::getWordCount);
            } else if ("update".equals(sortBy)) {
                wrapper.orderByDesc(Novel::getLastUpdateTime);
            } else {
                wrapper.orderByDesc(Novel::getClickCount);
            }
        } else if (StrUtil.isBlank(keyword)) {
            wrapper.orderByDesc(Novel::getClickCount);
        }
        
        novelMapper.selectPage(novelPage, wrapper);
        
        return PageResult.of(novelPage.getRecords(), novelPage.getTotal(), novelPage.getCurrent(), novelPage.getSize());
    }
    
    public PageResult<Novel> searchByPinyin(String pinyin, Long categoryId, Integer page, Integer size) {
        if (StrUtil.isBlank(pinyin)) {
            return search(null, categoryId, null, page, size);
        }
        
        LambdaQueryWrapper<Novel> wrapper = Wrappers.lambdaQuery();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode());
        
        if (categoryId != null) {
            wrapper.eq(Novel::getCategoryId, categoryId);
        }
        
        List<Novel> allNovels = novelMapper.selectList(wrapper);
        
        String lowerPinyin = pinyin.toLowerCase();
        Set<Long> matchedIds = new LinkedHashSet<>();
        
        for (Novel novel : allNovels) {
            if (matchPinyin(novel.getNovelName(), lowerPinyin)) {
                matchedIds.add(novel.getId());
            }
        }
        
        if (matchedIds.isEmpty()) {
            return PageResult.of(List.of(), 0L, (long) page, (long) size);
        }
        
        Page<Novel> novelPage = new Page<>(page, size);
        LambdaQueryWrapper<Novel> pageWrapper = Wrappers.lambdaQuery();
        pageWrapper.in(Novel::getId, matchedIds).orderByDesc(Novel::getClickCount);
        
        novelMapper.selectPage(novelPage, pageWrapper);
        
        return PageResult.of(novelPage.getRecords(), novelPage.getTotal(), novelPage.getCurrent(), novelPage.getSize());
    }
    
    public List<String> getSuggestions(String keyword, Integer limit) {
        if (StrUtil.isBlank(keyword)) {
            return List.of();
        }
        
        LambdaQueryWrapper<Novel> wrapper = Wrappers.lambdaQuery();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .like(Novel::getNovelName, keyword)
                .orderByDesc(Novel::getClickCount)
                .last("LIMIT " + limit);
        
        List<Novel> novels = novelMapper.selectList(wrapper);
        
        return novels.stream()
                .map(Novel::getNovelName)
                .collect(Collectors.toList());
    }
    
    public String getPinyinInitials(String text) {
        return convertToPinyinInitials(text);
    }
    
    public String getFullPinyin(String text) {
        return convertToFullPinyin(text);
    }
    
    private boolean matchPinyin(String text, String pinyin) {
        if (text == null) {
            return false;
        }
        
        String textPinyinInitials = convertToPinyinInitials(text);
        if (textPinyinInitials.toLowerCase().contains(pinyin)) {
            return true;
        }
        
        String textFullPinyin = convertToFullPinyin(text);
        if (textFullPinyin.toLowerCase().contains(pinyin)) {
            return true;
        }
        
        if (text.toLowerCase().contains(pinyin)) {
            return true;
        }
        
        return false;
    }
    
    private String convertToPinyinInitials(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= '\u4e00' && c <= '\u9fa5') {
                try {
                    String[] pinyins = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (pinyins != null && pinyins.length > 0) {
                        sb.append(pinyins[0].charAt(0));
                    }
                } catch (BadHanyuPinyinOutputFormatCombination e) {
                    log.warn("拼音转换失败: {}", c, e);
                }
            } else if (Character.isLetter(c)) {
                sb.append(Character.toLowerCase(c));
            } else if (Character.isDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }
    
    private String convertToFullPinyin(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= '\u4e00' && c <= '\u9fa5') {
                try {
                    String[] pinyins = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (pinyins != null && pinyins.length > 0) {
                        sb.append(pinyins[0]);
                    }
                } catch (BadHanyuPinyinOutputFormatCombination e) {
                    log.warn("拼音转换失败: {}", c, e);
                }
            } else if (Character.isLetter(c)) {
                sb.append(Character.toLowerCase(c));
            } else if (Character.isDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
