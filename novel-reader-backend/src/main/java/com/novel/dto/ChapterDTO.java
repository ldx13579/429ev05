package com.novel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChapterDTO {
    
    private Long id;
    
    @NotNull(message = "小说ID不能为空")
    private Long novelId;
    
    @NotBlank(message = "章节名称不能为空")
    private String chapterName;
    
    private String content;
    
    private Integer isVip;
    
    private Integer status;
    
    private LocalDateTime scheduledTime;
}
