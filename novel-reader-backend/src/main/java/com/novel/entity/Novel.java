package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_novel")
public class Novel extends BaseEntity {
    
    private Long authorId;
    
    private String novelName;
    
    private String cover;
    
    private String description;
    
    private Long categoryId;
    
    private String categoryName;
    
    private String tags;
    
    private Integer wordCount;
    
    private Integer chapterCount;
    
    private Integer status;
    
    private Integer isVip;
    
    private BigDecimal price;
    
    private Long clickCount;
    
    private Long collectCount;
    
    private Long subscribeCount;
    
    private Long commentCount;
    
    private Double score;
    
    private LocalDateTime lastUpdateTime;
    
    private String lastChapterName;
}
