package com.novel.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BookListDTO {
    
    private Long id;
    
    @NotBlank(message = "书单名称不能为空")
    private String name;
    
    private String cover;
    
    private String description;
    
    private Integer isPublic;
}
