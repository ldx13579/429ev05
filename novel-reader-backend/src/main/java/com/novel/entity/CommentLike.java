package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_comment_like")
public class CommentLike extends BaseEntity {
    
    private Long userId;
    
    private Long commentId;
}
