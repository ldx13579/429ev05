package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_social_user")
public class SocialUser extends BaseEntity {
    
    private Long userId;
    
    private String socialType;
    
    private String socialId;
    
    private String socialName;
    
    private String socialAvatar;
    
    private String accessToken;
    
    private String refreshToken;
    
    private Long expiresIn;
}
