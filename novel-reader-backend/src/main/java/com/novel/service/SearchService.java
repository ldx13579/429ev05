package com.novel.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.entity.Novel;
import com.novel.entity.User;
import com.novel.enums.NovelStatusEnum;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {
    
    private final NovelMapper novelMapper;
    private final UserMapper userMapper;
    
    private static final Map<Character, Character> PINYIN_MAP = new HashMap<>();
    
    static {
        PINYIN_MAP.put('a', '阿');
        PINYIN_MAP.put('b', '八');
        PINYIN_MAP.put('c', '擦');
        PINYIN_MAP.put('d', '大');
        PINYIN_MAP.put('e', '恶');
        PINYIN_MAP.put('f', '发');
        PINYIN_MAP.put('g', '个');
        PINYIN_MAP.put('h', '和');
        PINYIN_MAP.put('j', '就');
        PINYIN_MAP.put('k', '可');
        PINYIN_MAP.put('l', '了');
        PINYIN_MAP.put('m', '么');
        PINYIN_MAP.put('n', '你');
        PINYIN_MAP.put('o', '哦');
        PINYIN_MAP.put('p', '平');
        PINYIN_MAP.put('q', '其');
        PINYIN_MAP.put('r', '人');
        PINYIN_MAP.put('s', '是');
        PINYIN_MAP.put('t', '他');
        PINYIN_MAP.put('w', '我');
        PINYIN_MAP.put('x', '小');
        PINYIN_MAP.put('y', '一');
        PINYIN_MAP.put('z', '在');
    }
    
    public PageResult<Novel> search(String keyword, Long categoryId, String sortBy, Integer page, Integer size) {
        Page<Novel> novelPage = new Page<>(page, size);
        
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode());
        
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w
                    .like(Novel::getNovelName, keyword)
                    .or().like(Novel::getDescription, keyword)
                    .or().apply("MATCH(novel_name, description) AGAINST ({0})", keyword)
            );
        }
        
        if (categoryId != null) {
            wrapper.eq(Novel::getCategoryId, categoryId);
        }
        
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
        
        novelMapper.selectPage(novelPage, wrapper);
        
        List<Novel> novels = novelPage.getRecords();
        
        if (StrUtil.isNotBlank(keyword)) {
            novels = sortByRelevance(novels, keyword);
        }
        
        return PageResult.of(novels, novelPage.getTotal(), novelPage.getCurrent(), novelPage.getSize());
    }
    
    public PageResult<Novel> searchByPinyin(String pinyin, Long categoryId, Integer page, Integer size) {
        if (StrUtil.isBlank(pinyin)) {
            return search(null, categoryId, null, page, size);
        }
        
        Set<Long> candidateIds = new HashSet<>();
        String lowerPinyin = pinyin.toLowerCase();
        
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode());
        
        if (categoryId != null) {
            wrapper.eq(Novel::getCategoryId, categoryId);
        }
        
        List<Novel> allNovels = novelMapper.selectList(wrapper);
        
        for (Novel novel : allNovels) {
            if (matchPinyin(novel.getNovelName(), lowerPinyin)) {
                candidateIds.add(novel.getId());
            }
        }
        
        Page<Novel> novelPage = new Page<>(page, size);
        LambdaQueryWrapper<Novel> pageWrapper = new LambdaQueryWrapper<>();
        pageWrapper.in(Novel::getId, candidateIds).orderByDesc(Novel::getClickCount);
        
        novelMapper.selectPage(novelPage, pageWrapper);
        
        return PageResult.of(novelPage.getRecords(), novelPage.getTotal(), novelPage.getCurrent(), novelPage.getSize());
    }
    
    public List<String> getSuggestions(String keyword, Integer limit) {
        if (StrUtil.isBlank(keyword)) {
            return List.of();
        }
        
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .like(Novel::getNovelName, keyword)
                .orderByDesc(Novel::getClickCount)
                .last("LIMIT " + limit);
        
        List<Novel> novels = novelMapper.selectList(wrapper);
        
        return novels.stream()
                .map(Novel::getNovelName)
                .collect(Collectors.toList());
    }
    
    private List<Novel> sortByRelevance(List<Novel> novels, String keyword) {
        return novels.stream()
                .sorted((n1, n2) -> {
                    int score1 = calculateRelevance(n1, keyword);
                    int score2 = calculateRelevance(n2, keyword);
                    return Integer.compare(score2, score1);
                })
                .collect(Collectors.toList());
    }
    
    private int calculateRelevance(Novel novel, String keyword) {
        int score = 0;
        String name = novel.getNovelName();
        String desc = novel.getDescription();
        
        if (name != null && name.contains(keyword)) {
            score += 100;
            if (name.startsWith(keyword)) {
                score += 50;
            }
        }
        
        if (desc != null && desc.contains(keyword)) {
            score += 10;
        }
        
        score += novel.getClickCount() / 1000;
        
        return score;
    }
    
    private boolean matchPinyin(String text, String pinyin) {
        if (text == null) {
            return false;
        }
        
        String textPinyin = convertToPinyinInitials(text);
        
        if (textPinyin.contains(pinyin)) {
            return true;
        }
        
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.toString(c).toLowerCase().contains(pinyin)) {
                return true;
            }
        }
        
        return false;
    }
    
    private String convertToPinyinInitials(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= '\u4e00' && c <= '\u9fa5') {
                for (Map.Entry<Character, Character> entry : PINYIN_MAP.entrySet()) {
                    if (entry.getValue() == c) {
                        sb.append(entry.getKey());
                        break;
                    }
                }
            } else if (Character.isLetter(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }
}
