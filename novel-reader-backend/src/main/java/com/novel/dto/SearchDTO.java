package com.novel.dto;

import lombok.Data;

@Data
public class SearchDTO {
    
    private String keyword;
    
    private Long categoryId;
    
    private String sortBy;
    
    private Integer page;
    
    private Integer size;
}
