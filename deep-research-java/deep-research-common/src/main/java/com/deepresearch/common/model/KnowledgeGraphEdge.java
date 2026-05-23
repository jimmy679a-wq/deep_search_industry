package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class KnowledgeGraphEdge {
    private String source;
    private String target;
    private String relation;
}
