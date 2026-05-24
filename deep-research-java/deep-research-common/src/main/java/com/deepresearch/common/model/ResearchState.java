package com.deepresearch.common.model;

import com.deepresearch.common.enums.ResearchPhase;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@Data
@NoArgsConstructor
public class ResearchState {

    // ── Core ──────────────────────────────────────────────
    private String query;
    private String sessionId;
    private ResearchPhase phase = ResearchPhase.INIT;
    private int iteration = 0;
    private int maxIterations = 3;

    // ── Search flags ──────────────────────────────────────
    private boolean searchWeb = true;
    private boolean searchLocal = false;
    private Long selectedKbId;

    // ── Planning ──────────────────────────────────────────
    private List<Section> outline = new ArrayList<>();
    private Map<String, Object> mindMap = new HashMap<>();
    private List<String> keyEntities = new ArrayList<>();
    private List<String> researchQuestions = new ArrayList<>();
    private List<Hypothesis> hypotheses = new ArrayList<>();
    private Map<String, Object> knowledgeGraph = new HashMap<>() {{
        put("nodes", new ArrayList<>());
        put("edges", new ArrayList<>());
    }};

    // ── Research ──────────────────────────────────────────
    private List<Fact> facts = new ArrayList<>();
    private List<DataPoint> dataPoints = new ArrayList<>();
    private List<Map<String, Object>> rawSources = new ArrayList<>();

    // ── Analysis ──────────────────────────────────────────
    private List<Chart> charts = new ArrayList<>();
    private List<Map<String, Object>> codeExecutions = new ArrayList<>();
    private List<String> insights = new ArrayList<>();

    // ── Writing ───────────────────────────────────────────
    private Map<String, String> draftSections = new HashMap<>();
    private String finalReport;
    private List<Reference> references = new ArrayList<>();

    // ── Review ────────────────────────────────────────────
    private List<Feedback> criticFeedback = new ArrayList<>();
    private int unresolvedIssues = 0;
    private double qualityScore = 0.0;
    private List<String> pendingSearchQueries = new ArrayList<>();

    // ── Infrastructure ────────────────────────────────────
    private List<Map<String, Object>> logs = new ArrayList<>();
    private List<String> errors = new ArrayList<>();
    private List<Map<String, Object>> messages = new ArrayList<>();

    @JsonIgnore
    private transient Object transientMessageSink;
}
