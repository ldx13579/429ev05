package com.novel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NovelDTO {
    
    private Long id;
    
    @NotBlank(message = "小说名称不能为空")
    private String novelName;
    
    private String cover;
    
    @NotBlank(message = "小说简介不能为空")
    private String description;
    
    @NotNull(message = "分类不能为空")
    private Long categoryId;
    
    private String tags;
    
    private Integer isVip;
}
