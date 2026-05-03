package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_chapter_purchase")
public class ChapterPurchase extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private Long chapterId;
    
    private Integer chapterNum;
    
    private BigDecimal price;
    
    private Integer status;
    
    private String transactionId;
}
