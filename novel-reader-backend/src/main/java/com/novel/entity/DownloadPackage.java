package com.novel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_download_package")
public class DownloadPackage extends BaseEntity {
    
    private Long userId;
    
    private Long novelId;
    
    private String chapterIds;
    
    private String packageName;
    
    private String fileUrl;
    
    private String password;
    
    private LocalDateTime expireTime;
    
    private Integer downloadCount;
    
    private Integer status;
}
