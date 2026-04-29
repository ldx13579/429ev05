package com.novel.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum NovelStatusEnum {
    
    DRAFT(0, "草稿"),
    REVIEWING(1, "审核中"),
    SERIALIZING(2, "连载中"),
    COMPLETED(3, "已完结"),
    OFF_SHELF(4, "已下架");
    
    private final Integer code;
    private final String desc;
    
    public static NovelStatusEnum getByCode(Integer code) {
        for (NovelStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
