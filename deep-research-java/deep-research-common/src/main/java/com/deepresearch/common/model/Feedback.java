package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class Feedback {
    private String id;
    private String targetSection;
    private String issueType;
    private String severity;
    private String location;
    private String description;
    private String evidence;
    private String suggestion;
    private boolean requiresNewSearch = false;
    private String searchQuery;
    private boolean resolved = false;
}
