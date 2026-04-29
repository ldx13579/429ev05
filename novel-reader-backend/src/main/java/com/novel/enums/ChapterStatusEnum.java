package com.novel.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChapterStatusEnum {
    
    DRAFT(0, "草稿"),
    PENDING(1, "待发布"),
    PUBLISHED(2, "已发布"),
    OFF_SHELF(3, "已下架");
    
    private final Integer code;
    private final String desc;
    
    public static ChapterStatusEnum getByCode(Integer code) {
        for (ChapterStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
