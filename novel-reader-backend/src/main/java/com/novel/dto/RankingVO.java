package com.novel.dto;

import lombok.Data;

@Data
public class RankingVO {
    
    private Long novelId;
    
    private String novelName;
    
    private String cover;
    
    private String authorName;
    
    private Long categoryId;
    
    private String categoryName;
    
    private String description;
    
    private Long clickCount;
    
    private Long collectCount;
    
    private Long subscribeCount;
    
    private Double score;
    
    private Long rankingValue;
}
