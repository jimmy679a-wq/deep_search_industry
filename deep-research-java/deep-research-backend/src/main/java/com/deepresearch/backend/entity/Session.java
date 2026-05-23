package com.deepresearch.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sessions")
public class Session {
    @TableId(type = IdType.INPUT)
    private String id;
    private Long userId;
    private String query;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
