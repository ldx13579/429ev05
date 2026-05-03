package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_daily_statistics")
public class DailyStatistics extends BaseEntity {
    
    private Long novelId;
    
    private LocalDate statisticsDate;
    
    private Long clickCount;
    
    private Long collectCount;
    
    private Long subscribeCount;
    
    private BigDecimal rewardAmount;
    
    private Long commentCount;
}
