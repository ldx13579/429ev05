package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_book_list_collection")
public class BookListCollection extends BaseEntity {
    
    private Long userId;
    
    private Long bookListId;
}
