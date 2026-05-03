package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_book_list")
public class BookList extends BaseEntity {
    
    private Long userId;
    
    private String name;
    
    private String cover;
    
    private String description;
    
    private Integer isPublic;
    
    private Integer novelCount;
    
    private Long collectCount;
    
    private Integer status;
}
