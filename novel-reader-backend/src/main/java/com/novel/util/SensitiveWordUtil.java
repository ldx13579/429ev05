package com.novel.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class SensitiveWordUtil {
    
    private final Map<Character, Object> sensitiveWordMap = new HashMap<>();
    
    private static final char END_FLAG = '0';
    
    private static final String[] DEFAULT_SENSITIVE_WORDS = {
            "色情", "赌博", "毒品", "暴力", "恐怖", "诈骗", "走私",
            "反动", "邪教", "迷信", "淫秽", "赌博网站", "六合彩",
            "卖淫", "嫖娼", "赌博网站", "卖枪支", "卖毒品", "办证",
            "刻章", "假币", "军火", "弹药", "爆炸物", "管制刀具"
    };
    
    @PostConstruct
    public void init() {
        Set<String> words = new HashSet<>(Arrays.asList(DEFAULT_SENSITIVE_WORDS));
        addSensitiveWords(words);
        log.info("敏感词库初始化完成，共加载 {} 个敏感词", words.size());
    }
    
    public void addSensitiveWords(Set<String> words) {
        if (CollUtil.isEmpty(words)) {
            return;
        }
        
        for (String word : words) {
            if (StrUtil.isBlank(word)) {
                continue;
            }
            
            Map<Character, Object> currentMap = sensitiveWordMap;
            for (int i = 0; i < word.length(); i++) {
                char c = word.charAt(i);
                Object obj = currentMap.get(c);
                
                if (obj == null) {
                    Map<Character, Object> newMap = new HashMap<>();
                    currentMap.put(c, newMap);
                    currentMap = newMap;
                } else {
                    currentMap = (Map<Character, Object>) obj;
                }
                
                if (i == word.length() - 1) {
                    currentMap.put(END_FLAG, null);
                }
            }
        }
    }
    
    public boolean containsSensitiveWord(String text) {
        if (StrUtil.isBlank(text)) {
            return false;
        }
        
        for (int i = 0; i < text.length(); i++) {
            if (checkSensitiveWord(text, i) > 0) {
                return true;
            }
        }
        
        return false;
    }
    
    public String filterSensitiveWord(String text, char replaceChar) {
        if (StrUtil.isBlank(text)) {
            return text;
        }
        
        StringBuilder result = new StringBuilder(text);
        int pos = 0;
        
        while (pos < text.length()) {
            int len = checkSensitiveWord(text, pos);
            if (len > 0) {
                for (int i = 0; i < len; i++) {
                    result.setCharAt(pos + i, replaceChar);
                }
                pos += len;
            } else {
                pos++;
            }
        }
        
        return result.toString();
    }
    
    public String filterSensitiveWord(String text) {
        return filterSensitiveWord(text, '*');
    }
    
    private int checkSensitiveWord(String text, int beginIndex) {
        Map<Character, Object> currentMap = sensitiveWordMap;
        int matchLength = 0;
        int maxMatchLength = 0;
        
        for (int i = beginIndex; i < text.length(); i++) {
            char c = text.charAt(i);
            currentMap = (Map<Character, Object>) currentMap.get(c);
            
            if (currentMap == null) {
                break;
            }
            
            matchLength++;
            
            if (currentMap.containsKey(END_FLAG)) {
                maxMatchLength = matchLength;
            }
        }
        
        return maxMatchLength;
    }
}
