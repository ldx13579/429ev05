package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_chapter")
public class Chapter extends BaseEntity {
    
    private Long novelId;
    
    private Integer chapterNum;
    
    private String chapterName;
    
    private String content;
    
    private Integer wordCount;
    
    private Integer status;
    
    private Integer isVip;
    
    private LocalDateTime publishTime;
    
    private LocalDateTime scheduledTime;
    
    private Long clickCount;
    
    private Integer isPaid;
    
    private BigDecimal price;
    
    private Integer previewRatio;
}
