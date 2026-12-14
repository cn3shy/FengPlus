package com.fengplus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_file")
public class FileRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String originalName;

    private String storedPath;

    private String contentType;

    private Long sizeBytes;

    private Integer isPublic;

    private LocalDateTime createdAt;
}
