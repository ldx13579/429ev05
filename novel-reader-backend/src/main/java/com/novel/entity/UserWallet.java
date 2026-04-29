package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_wallet")
public class UserWallet extends BaseEntity {
    
    private Long userId;
    
    private BigDecimal balance;
    
    private BigDecimal totalIncome;
    
    private BigDecimal totalExpense;
}
