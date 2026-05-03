package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_penalty")
public class UserPenalty extends BaseEntity {
    
    private Long userId;
    
    private String reason;
    
    private Integer penaltyType;
    
    private Integer penaltyLevel;
    
    private LocalDateTime startTime;
    
    private LocalDateTime endTime;
    
    private Integer status;
}
