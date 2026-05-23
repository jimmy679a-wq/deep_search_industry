package com.deepresearch.common.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class Hypothesis {
    private String id;
    private String content;
    private String status = "unverified";
    private List<String> evidenceFor = new ArrayList<>();
    private List<String> evidenceAgainst = new ArrayList<>();
}
