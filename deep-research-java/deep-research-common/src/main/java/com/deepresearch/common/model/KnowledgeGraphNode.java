package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class KnowledgeGraphNode {
    private String id;
    private String name;
    private String type;
    private int importance;
}
