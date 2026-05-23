package com.deepresearch.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("industry_data")
public class IndustryData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String industryName;
    private String dataType;
    private BigDecimal value;
    private String unit;
    private Integer year;
    private LocalDateTime collectedAt;
}
