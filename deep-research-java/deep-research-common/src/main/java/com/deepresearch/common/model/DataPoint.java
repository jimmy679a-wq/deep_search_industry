package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DataPoint {
    private String id;
    private String name;
    private String value;
    private String unit;
    private Integer year;
    private String source;
    private double confidence;
}
