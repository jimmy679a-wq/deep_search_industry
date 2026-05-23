package com.deepresearch.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("knowledge_bases")
public class KnowledgeBase {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long userId;
    private String description;
    private Integer documentCount = 0;
    private LocalDateTime createdAt;
}
