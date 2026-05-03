package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_reading_history")
public class ReadingHistory extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private Long chapterId;
    
    private Integer chapterNum;
    
    private Integer scrollPosition;
    
    private LocalDateTime lastReadTime;
}
