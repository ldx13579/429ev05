package com.novel.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserRoleEnum {
    
    USER(1, "普通用户"),
    AUTHOR(2, "作者"),
    ADMIN(3, "管理员");
    
    private final Integer code;
    private final String desc;
    
    public static UserRoleEnum getByCode(Integer code) {
        for (UserRoleEnum role : values()) {
            if (role.getCode().equals(code)) {
                return role;
            }
        }
        return null;
    }
}
