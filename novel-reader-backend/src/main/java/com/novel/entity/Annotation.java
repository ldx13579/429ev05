package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_annotation")
public class Annotation extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private Long chapterId;
    
    private Integer startIndex;
    
    private Integer endIndex;
    
    private String selectedText;
    
    private String content;
    
    private String highlightColor;
    
    private Integer type;
}
