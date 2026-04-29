package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_book_list_item")
public class BookListItem extends BaseEntity {
    
    private Long bookListId;
    
    private Long novelId;
    
    private Integer sort;
}
