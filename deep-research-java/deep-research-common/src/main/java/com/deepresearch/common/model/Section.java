package com.deepresearch.common.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Section {
    private String id;
    private String title;
    private String description;
    private String sectionType = "mixed";
    private boolean requiresData = false;
    private boolean requiresChart = false;
    private int priority;
    private List<String> searchQueries = new ArrayList<>();
    private String status = "pending";
}
