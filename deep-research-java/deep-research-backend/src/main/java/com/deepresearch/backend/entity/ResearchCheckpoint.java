package com.deepresearch.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("research_checkpoints")
public class ResearchCheckpoint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String sessionId;
    private String phase;
    private String stateJson;
    private LocalDateTime createdAt;
}
