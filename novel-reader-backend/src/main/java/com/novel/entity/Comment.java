package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_comment")
public class Comment extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private Long chapterId;
    
    private Long parentId;
    
    private Long replyToUserId;
    
    private String content;
    
    private Integer likeCount;
    
    private Integer replyCount;
    
    private Integer status;
    
    private Integer type;
}
