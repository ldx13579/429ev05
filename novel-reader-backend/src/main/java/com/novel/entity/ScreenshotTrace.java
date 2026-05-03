package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_screenshot_trace")
public class ScreenshotTrace extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private Long chapterId;
    
    private String traceId;
    
    private String watermarkInfo;
    
    private String imageHash;
    
    private Integer reportCount;
    
    private Integer status;
}
