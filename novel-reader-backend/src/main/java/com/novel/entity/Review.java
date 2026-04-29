package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_review")
public class Review extends BaseEntity {
    
    private Long novelId;
    
    private Long reviewerId;
    
    private String reviewContent;
    
    private Integer status;
    
    private String rejectReason;
}
