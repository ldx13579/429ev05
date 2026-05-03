package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_collection")
public class UserCollection extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
}
