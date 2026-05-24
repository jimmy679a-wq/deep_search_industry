package com.deepresearch.backend.agent;

import com.deepresearch.backend.service.KnowledgeService;
import com.deepresearch.backend.service.SearchService;
import com.deepresearch.backend.service.VectorSearchService;
import com.deepresearch.backend.service.WebContentService;
import com.deepresearch.backend.util.PromptLoader;
import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.*;
import com.deepresearch.common.util.FactFingerprintUtil;
import com.deepresearch.common.util.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Sinks;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class DeepScout extends BaseAgent {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private final SearchService searchService;
    private final WebContentService webContentService;
    private final KnowledgeService knowledgeService;
    private Set<String> seenFingerprints;

    public DeepScout(ChatLanguageModel chatModel, SearchService searchService,
                     WebContentService webContentService, KnowledgeService knowledgeService) {
        super(chatModel);
        this.searchService = searchService;
        this.webContentService = webContentService;
        this.knowledgeService = knowledgeService;
    }

    @Override
    public String getName() { return "DeepScout"; }

    @Override
    public void process(ResearchState state, Sinks.Many<SseEvent> sink) {
        if (state.getPhase() != ResearchPhase.RESEARCHING && state.getPhase() != ResearchPhase.RE_RESEARCHING) {
            return;
        }

        seenFingerprints = new HashSet<>();
        for (Fact f : state.getFacts()) {
            seenFingerprints.add(FactFingerprintUtil.computeFingerprint(f.getContent()));
        }

        addThought(state, sink, "开始深度信息搜索和收集...");

        // Handle supplementary search for re-research
        if (state.getPhase() == ResearchPhase.RE_RESEARCHING && !state.getPendingSearchQueries().isEmpty()) {
            addThought(state, sink, "根据审核反馈，补充搜索: " + String.join(", ", state.getPendingSearchQueries()));
            executeSupplementarySearch(state, sink);
            state.getPendingSearchQueries().clear();
        }

        // Research each pending section
        for (Section section : state.getOutline()) {
            if (!"pending".equals(section.getStatus()) && !"re_research".equals(section.getStatus())) {
                continue;
            }
            researchSection(state, sink, section, 0);
            section.setStatus("researched");
        }

        addThought(state, sink, String.format(
            "信息收集完成：共收集 %d 条事实，%d 个数据点",
            state.getFacts().size(), state.getDataPoints().size()
        ));
    }

    private void researchSection(ResearchState state, Sinks.Many<SseEvent> sink, Section section, int depth) {
        String sectionTitle = section.getTitle();
        List<String> searchQueries = section.getSearchQueries();
        if (searchQueries == null || searchQueries.isEmpty()) {
            searchQueries = List.of(sectionTitle);
        }

        addThought(state, sink, "正在研究章节: " + sectionTitle);

        boolean useKb = state.isSearchLocal() && state.getSelectedKbId() != null;
        boolean useWeb = state.isSearchWeb();
        List<SearchService.SearchResult> allResults = new ArrayList<>();
        StringBuilder fullContent = new StringBuilder();

        for (int i = 0; i < searchQueries.size(); i++) {
            String query = searchQueries.get(i);

            addMessage(state, sink, "search_progress", Map.of(
                "agent", getName(),
                "query", query,
                "section", sectionTitle,
                "progress", (i + 1) + "/" + searchQueries.size()
            ));

            // Knowledge base search
            if (useKb) {
                List<VectorSearchService.SearchResult> kbResults = knowledgeService.search(
                    state.getSelectedKbId(), query, 5);
                for (VectorSearchService.SearchResult kr : kbResults) {
                    SearchService.SearchResult sr = new SearchService.SearchResult();
                    sr.setTitle("知识库片段 #" + kr.docId);
                    sr.setUrl("");
                    sr.setSnippet(kr.text);
                    sr.setSummary(kr.text.length() > 200 ? kr.text.substring(0, 200) : kr.text);
                    sr.setSiteName("知识库 (score: " + String.format("%.2f", kr.score) + ")");
                    sr.setDate("");
                    allResults.add(sr);
                    fullContent.append("来源: 知识库文档 #").append(kr.docId).append("\n");
                    fullContent.append(kr.text, 0, Math.min(kr.text.length(), 3000)).append("\n\n");
                }
                if (!kbResults.isEmpty()) {
                    addMessage(state, sink, "search_results", Map.of(
                        "results", kbResults.stream().limit(5).map(r -> {
                            Map<String, Object> m = new HashMap<>();
                            m.put("id", "sr_" + UUID.randomUUID().toString().substring(0, 6));
                            m.put("title", "知识库片段 #" + r.docId);
                            m.put("source", "知识库 (score: " + String.format("%.2f", r.score) + ")");
                            m.put("url", "");
                            m.put("snippet", r.text.length() > 150 ? r.text.substring(0, 150) : r.text);
                            m.put("date", "");
                            return m;
                        }).collect(Collectors.toList()),
                        "isIncremental", true,
                        "searchType", "kb"
                    ));
                }
            }

            // Web search
            if (useWeb) {
                List<SearchService.SearchResult> results = searchService.search(query, 5);
                allResults.addAll(results);
                if (!results.isEmpty()) {
                    addMessage(state, sink, "search_results", Map.of(
                        "results", results.stream().limit(5).map(r -> {
                            Map<String, Object> m = new HashMap<>();
                            m.put("id", "sr_" + UUID.randomUUID().toString().substring(0, 6));
                            m.put("title", r.getTitle() != null ? r.getTitle().substring(0, Math.min(r.getTitle().length(), 80)) : "");
                            m.put("source", r.getSiteName() != null ? r.getSiteName() : "未知来源");
                            m.put("url", r.getUrl() != null ? r.getUrl() : "");
                            m.put("snippet", r.getSummary() != null ? r.getSummary() : (r.getSnippet() != null ? r.getSnippet() : ""));
                            m.put("date", r.getDate() != null ? r.getDate() : "");
                            return m;
                        }).collect(Collectors.toList()),
                        "isIncremental", true,
                        "searchType", "web"
                    ));
                }
            }
        }

        // Deep read top web results (skip for KB since chunks already contain full text)
        if (useWeb) {
            for (SearchService.SearchResult r : allResults.stream().limit(3).collect(Collectors.toList())) {
                if (r.getUrl() != null && !r.getUrl().isBlank()) {
                    String content = webContentService.extractContent(r.getUrl());
                    if (!content.isBlank()) {
                        fullContent.append("来源: ").append(r.getTitle()).append("\n");
                        fullContent.append("URL: ").append(r.getUrl()).append("\n");
                        fullContent.append(content, 0, Math.min(content.length(), 3000)).append("\n\n");
                    }
                }
            }
        }

        // Analyze with LLM
        try {
            String resultsText = allResults.stream()
                .map(r -> "标题: " + r.getTitle() + "\n来源: " + r.getSiteName() + "\nURL: " + r.getUrl() +
                    "\n摘要: " + (r.getSummary() != null ? r.getSummary() : r.getSnippet()))
                .collect(Collectors.joining("\n---\n"));

            String hypothesesText = state.getHypotheses().stream()
                .map(h -> h.getId() + ": " + h.getContent() + " (状态: " + h.getStatus() + ")")
                .collect(Collectors.joining("\n"));

            String prompt = PromptLoader.load("scout_search_analysis.txt", Map.of(
                "query", state.getQuery(),
                "section_title", sectionTitle,
                "section_description", section.getDescription() != null ? section.getDescription() : "",
                "hypotheses", hypothesesText.isBlank() ? "无" : hypothesesText,
                "search_results", resultsText + "\n\n" + fullContent
            ));

            String response = callLlm(prompt);
            String jsonStr = JsonParser.extractJsonString(response);
            if (jsonStr == null) {
                log.warn("[{}] Failed to parse analysis for section {}", getName(), sectionTitle);
                return;
            }

            JsonNode analysis = objectMapper.readTree(jsonStr);
            processAnalysis(state, sink, section.getId(), analysis, depth);

        } catch (Exception e) {
            log.error("[{}] Analysis failed for section {}: {}", getName(), sectionTitle, e.getMessage());
        }
    }

    private void processAnalysis(ResearchState state, Sinks.Many<SseEvent> sink,
                                  String sectionId, JsonNode analysis, int depth) {
        // Extract facts
        JsonNode factsNode = analysis.path("extracted_facts");
        if (factsNode.isArray()) {
            for (JsonNode factNode : factsNode) {
                String content = factNode.path("content").asText("");
                if (content.isBlank()) continue;

                String fingerprint = FactFingerprintUtil.computeFingerprint(content);
                if (seenFingerprints.contains(fingerprint)) continue;
                seenFingerprints.add(fingerprint);

                Fact fact = new Fact();
                fact.setId("fact_" + UUID.randomUUID().toString().substring(0, 8));
                fact.setContent(content);
                fact.setSourceUrl(factNode.path("source_url").asText(""));
                fact.setSourceName(factNode.path("source_name").asText(""));
                fact.setSourceType(factNode.path("source_type").asText("news"));
                fact.setCredibilityScore(factNode.path("credibility_score").asDouble(0.5));
                fact.setExtractedAt(LocalDateTime.now().toString());
                fact.setRelatedSections(List.of(sectionId));
                fact.setVerified(false);
                fact.setRelatedHypothesis(factNode.path("related_hypothesis").asText(null));
                fact.setHypothesisSupport(factNode.path("hypothesis_support").asText("neutral"));
                fact.setMetadata(new HashMap<>());
                state.getFacts().add(fact);

                // Extract data points
                JsonNode dpNode = factNode.path("data_points");
                if (dpNode.isArray()) {
                    for (JsonNode dp : dpNode) {
                        DataPoint dataPoint = new DataPoint();
                        dataPoint.setId("dp_" + UUID.randomUUID().toString().substring(0, 8));
                        dataPoint.setName(dp.path("name").asText(""));
                        dataPoint.setValue(dp.path("value").asText(""));
                        dataPoint.setUnit(dp.path("unit").asText(""));
                        dataPoint.setYear(dp.path("year").isNull() ? null : dp.path("year").asInt());
                        dataPoint.setSource(fact.getSourceName());
                        dataPoint.setConfidence(fact.getCredibilityScore());
                        state.getDataPoints().add(dataPoint);
                    }
                }
            }
        }

        // Update hypothesis evidence
        JsonNode hypEvidence = analysis.path("hypothesis_evidence");
        if (hypEvidence.isArray()) {
            List<Hypothesis> hypotheses = state.getHypotheses();
            for (JsonNode ev : hypEvidence) {
                String hId = ev.path("hypothesis_id").asText("");
                String evType = ev.path("evidence_type").asText("");
                String evSummary = ev.path("evidence_summary").asText("");
                updateHypothesisStatus(hypotheses, hId, evType, evSummary);
            }
        }

        // Update knowledge graph
        JsonNode entitiesNode = analysis.path("entities_discovered");
        if (entitiesNode.isArray()) {
            updateKnowledgeGraph(state, entitiesNode);
        }

        // Recursive search
        if (depth < 2) {
            JsonNode tracingQueries = analysis.path("source_tracing_queries");
            if (tracingQueries.isArray() && tracingQueries.size() > 0) {
                List<String> queries = new ArrayList<>();
                tracingQueries.forEach(q -> queries.add(q.asText()));
                executeDeepSearch(state, sink, sectionId,
                    queries.subList(0, Math.min(2, queries.size())), "source_tracing", depth + 1);
            }

            JsonNode followUpQueries = analysis.path("follow_up_queries");
            if (followUpQueries.isArray() && followUpQueries.size() > 0) {
                List<String> queries = new ArrayList<>();
                followUpQueries.forEach(q -> queries.add(q.asText()));
                addThought(state, sink, "追踪发现的线索: " +
                    String.join(", ", queries.subList(0, Math.min(2, queries.size()))));
                executeDeepSearch(state, sink, sectionId,
                    queries.subList(0, Math.min(2, queries.size())), "follow_up", depth + 1);
            }
        }
    }

    private void updateHypothesisStatus(List<Hypothesis> hypotheses, String hId, String evType, String evSummary) {
        for (Hypothesis h : hypotheses) {
            if (h.getId().equals(hId)) {
                if ("supports".equals(evType)) {
                    h.getEvidenceFor().add(evSummary);
                    if (h.getEvidenceFor().size() >= 2) h.setStatus("supported");
                } else if ("refutes".equals(evType)) {
                    h.getEvidenceAgainst().add(evSummary);
                    if (h.getEvidenceAgainst().size() >= 2) h.setStatus("refuted");
                } else {
                    if ("unverified".equals(h.getStatus())) h.setStatus("partially_supported");
                }
                break;
            }
        }
    }

    private void updateKnowledgeGraph(ResearchState state, JsonNode entitiesNode) {
        Map<String, Object> graph = state.getKnowledgeGraph();
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) graph.computeIfAbsent("nodes", k -> new ArrayList<>());
        List<Map<String, Object>> edges = (List<Map<String, Object>>) graph.computeIfAbsent("edges", k -> new ArrayList<>());
        Set<String> existingNames = nodes.stream().map(n -> (String) n.get("name")).collect(Collectors.toSet());

        for (JsonNode entity : entitiesNode) {
            String name = entity.path("name").asText("");
            if (name.isBlank() || existingNames.contains(name)) continue;

            Map<String, Object> node = new HashMap<>();
            node.put("id", "node_" + nodes.size());
            node.put("name", name);
            node.put("type", entity.path("type").asText("unknown"));
            nodes.add(node);
            existingNames.add(name);

            JsonNode relations = entity.path("relations");
            if (relations.isArray()) {
                for (JsonNode rel : relations) {
                    Map<String, Object> edge = new HashMap<>();
                    edge.put("source", name);
                    edge.put("relation", rel.asText());
                    edges.add(edge);
                }
            }
        }
    }

    private void executeDeepSearch(ResearchState state, Sinks.Many<SseEvent> sink,
                                    String sectionId, List<String> queries, String searchType, int depth) {
        boolean useKb = state.isSearchLocal() && state.getSelectedKbId() != null;
        boolean useWeb = state.isSearchWeb();

        for (String query : queries) {
            try {
                List<SearchService.SearchResult> results = new ArrayList<>();
                if (useKb) {
                    List<VectorSearchService.SearchResult> kbResults = knowledgeService.search(
                        state.getSelectedKbId(), query, 3);
                    for (VectorSearchService.SearchResult kr : kbResults) {
                        SearchService.SearchResult sr = new SearchService.SearchResult();
                        sr.setTitle("知识库片段 #" + kr.docId);
                        sr.setUrl("");
                        sr.setSnippet(kr.text);
                        sr.setSummary(kr.text.length() > 200 ? kr.text.substring(0, 200) : kr.text);
                        sr.setSiteName("知识库");
                        results.add(sr);
                    }
                }
                if (useWeb) {
                    results.addAll(searchService.search(query, 3));
                }
                if (results.isEmpty()) continue;

                StringBuilder content = new StringBuilder();
                for (SearchService.SearchResult r : results) {
                    content.append("标题: ").append(r.getTitle()).append("\n");
                    content.append("摘要: ").append(r.getSummary() != null ? r.getSummary() : r.getSnippet()).append("\n\n");
                }

                String prompt = PromptLoader.load("scout_deep_read.txt", Map.of(
                    "query", state.getQuery(),
                    "url", results.get(0).getUrl() != null ? results.get(0).getUrl() : "",
                    "title", results.get(0).getTitle() != null ? results.get(0).getTitle() : "",
                    "content", content.substring(0, Math.min(content.length(), 5000))
                ));

                String response = callLlm(prompt);
                String jsonStr = JsonParser.extractJsonString(response);
                if (jsonStr == null) continue;

                JsonNode analysis = objectMapper.readTree(jsonStr);
                JsonNode keyFacts = analysis.path("key_facts");
                if (keyFacts.isArray()) {
                    for (JsonNode kf : keyFacts) {
                        String factContent = kf.path("content").asText("");
                        if (factContent.isBlank()) continue;
                        String fingerprint = FactFingerprintUtil.computeFingerprint(factContent);
                        if (seenFingerprints.contains(fingerprint)) continue;
                        seenFingerprints.add(fingerprint);

                        Fact fact = new Fact();
                        fact.setId("fact_" + UUID.randomUUID().toString().substring(0, 8));
                        fact.setContent(factContent);
                        fact.setSourceUrl(results.get(0).getUrl());
                        fact.setSourceName(results.get(0).getSiteName());
                        fact.setCredibilityScore(kf.path("confidence").asDouble(0.5));
                        fact.setExtractedAt(LocalDateTime.now().toString());
                        fact.setRelatedSections(List.of(sectionId));
                        fact.setVerified(false);
                        fact.setMetadata(Map.of("search_type", searchType, "depth", depth));
                        state.getFacts().add(fact);
                    }
                }

            } catch (Exception e) {
                log.error("[{}] Deep search failed for [{}]: {}", getName(), query, e.getMessage());
            }
        }
    }

    private void executeSupplementarySearch(ResearchState state, Sinks.Many<SseEvent> sink) {
        boolean useKb = state.isSearchLocal() && state.getSelectedKbId() != null;
        boolean useWeb = state.isSearchWeb();
        List<String> queries = new ArrayList<>(state.getPendingSearchQueries());
        for (String query : queries) {
            try {
                List<SearchService.SearchResult> results = new ArrayList<>();
                if (useKb) {
                    List<VectorSearchService.SearchResult> kbResults = knowledgeService.search(
                        state.getSelectedKbId(), query, 5);
                    for (VectorSearchService.SearchResult kr : kbResults) {
                        SearchService.SearchResult sr = new SearchService.SearchResult();
                        sr.setTitle("知识库片段 #" + kr.docId);
                        sr.setUrl("");
                        sr.setSnippet(kr.text);
                        sr.setSummary(kr.text.length() > 200 ? kr.text.substring(0, 200) : kr.text);
                        sr.setSiteName("知识库");
                        results.add(sr);
                    }
                }
                if (useWeb) {
                    results.addAll(searchService.search(query, 5));
                }
                if (results.isEmpty()) continue;

                String resultsText = results.stream()
                    .map(r -> "标题: " + r.getTitle() + "\n来源: " + r.getSiteName() +
                        "\n摘要: " + (r.getSummary() != null ? r.getSummary() : r.getSnippet()))
                    .collect(Collectors.joining("\n---\n"));

                String prompt = PromptLoader.load("scout_supplementary.txt", Map.of(
                    "original_query", state.getQuery(),
                    "search_query", query,
                    "search_results", resultsText
                ));

                String response = callLlm(prompt);
                String jsonStr = JsonParser.extractJsonString(response);
                if (jsonStr == null) continue;

                JsonNode analysis = objectMapper.readTree(jsonStr);
                JsonNode extractedFacts = analysis.path("extracted_facts");
                if (extractedFacts.isArray()) {
                    for (JsonNode factNode : extractedFacts) {
                        String content = factNode.path("content").asText("");
                        if (content.isBlank()) continue;
                        String fingerprint = FactFingerprintUtil.computeFingerprint(content);
                        if (seenFingerprints.contains(fingerprint)) continue;
                        seenFingerprints.add(fingerprint);

                        Fact fact = new Fact();
                        fact.setId("fact_" + UUID.randomUUID().toString().substring(0, 8));
                        fact.setContent(content);
                        fact.setSourceUrl(factNode.path("source_url").asText(""));
                        fact.setSourceName(factNode.path("source_name").asText(""));
                        fact.setSourceType(factNode.path("source_type").asText("news"));
                        fact.setCredibilityScore(factNode.path("credibility_score").asDouble(0.5));
                        fact.setExtractedAt(LocalDateTime.now().toString());
                        fact.setRelatedSections(new ArrayList<>());
                        fact.setVerified(false);
                        fact.setMetadata(Map.of("supplementary", true));
                        state.getFacts().add(fact);
                    }
                }

            } catch (Exception e) {
                log.error("[{}] Supplementary search failed for [{}]: {}", getName(), query, e.getMessage());
            }
        }
    }
}
