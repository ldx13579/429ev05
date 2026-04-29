package com.novel.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentVO {
    
    private Long id;
    
    private Long userId;
    
    private String username;
    
    private String avatar;
    
    private Long novelId;
    
    private Long chapterId;
    
    private Long parentId;
    
    private Long replyToUserId;
    
    private String replyToUsername;
    
    private String content;
    
    private Integer likeCount;
    
    private Integer replyCount;
    
    private Boolean isLiked;
    
    private Integer type;
    
    private LocalDateTime createTime;
    
    private List<CommentVO> children;
}
