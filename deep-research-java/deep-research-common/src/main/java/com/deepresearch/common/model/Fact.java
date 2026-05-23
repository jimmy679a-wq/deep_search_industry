package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class Fact {
    private String id;
    private String content;
    private String sourceUrl;
    private String sourceName;
    private String sourceType;
    private double credibilityScore;
    private String extractedAt;
    private List<String> relatedSections = new ArrayList<>();
    private boolean verified = false;
    private String relatedHypothesis;
    private String hypothesisSupport;
    private Map<String, Object> metadata = new HashMap<>();
}
