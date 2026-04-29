package com.novel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CommentDTO {
    
    @NotNull(message = "小说ID不能为空")
    private Long novelId;
    
    private Long chapterId;
    
    private Long parentId;
    
    private Long replyToUserId;
    
    @NotBlank(message = "评论内容不能为空")
    private String content;
    
    private Integer type;
}
