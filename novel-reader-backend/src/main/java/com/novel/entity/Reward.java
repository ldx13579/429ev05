package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_reward")
public class Reward extends BaseEntity {
    
    private Long userId;
    
    private Long toUserId;
    
    private Long novelId;
    
    private Long chapterId;
    
    private BigDecimal amount;
    
    private String message;
    
    private Integer status;
}
