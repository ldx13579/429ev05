package com.novel.dto;

import com.novel.entity.Novel;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class BookListVO {
    
    private Long id;
    
    private Long userId;
    
    private String username;
    
    private String avatar;
    
    private String name;
    
    private String cover;
    
    private String description;
    
    private Integer isPublic;
    
    private Integer novelCount;
    
    private Long collectCount;
    
    private Boolean isCollected;
    
    private LocalDateTime createTime;
    
    private List<Novel> novels;
}
