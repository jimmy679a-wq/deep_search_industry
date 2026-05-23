package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
public class Chart {
    private String id;
    private String title;
    private String subtitle;
    private String chartType;
    private Map<String, Object> echartsOption = new HashMap<>();
    private String base64Image;
    private String description;
}
