package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_subscription")
public class UserSubscription extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private LocalDateTime subscribeTime;
    
    private BigDecimal amount;
    
    private Integer status;
}
