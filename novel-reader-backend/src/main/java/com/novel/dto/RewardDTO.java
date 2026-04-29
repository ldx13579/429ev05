package com.novel.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RewardDTO {
    
    @NotNull(message = "小说ID不能为空")
    private Long novelId;
    
    private Long chapterId;
    
    @NotNull(message = "打赏金额不能为空")
    @DecimalMin(value = "0.01", message = "打赏金额不能小于0.01")
    private BigDecimal amount;
    
    private String message;
}
