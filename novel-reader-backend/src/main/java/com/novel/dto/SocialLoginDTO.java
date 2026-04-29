package com.novel.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SocialLoginDTO {
    
    @NotBlank(message = "第三方类型不能为空")
    private String socialType;
    
    @NotBlank(message = "第三方ID不能为空")
    private String socialId;
    
    private String socialName;
    
    private String socialAvatar;
    
    private String accessToken;
}
