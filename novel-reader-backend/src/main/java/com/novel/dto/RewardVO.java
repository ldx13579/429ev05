package com.novel.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class RewardVO {
    
    private Long id;
    
    private Long userId;
    
    private String username;
    
    private String avatar;
    
    private Long novelId;
    
    private String novelName;
    
    private Long chapterId;
    
    private String chapterName;
    
    private BigDecimal amount;
    
    private String message;
    
    private LocalDateTime createTime;
}
