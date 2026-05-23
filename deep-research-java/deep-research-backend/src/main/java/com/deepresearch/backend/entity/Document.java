package com.deepresearch.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("documents")
public class Document {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long kbId;
    private String filename;
    private String fileType;
    private Long fileSize;
    private Integer chunkCount = 0;
    private LocalDateTime uploadedAt;
}
