package com.deepresearch.backend.agent;

import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.*;
import com.deepresearch.common.util.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.deepresearch.backend.util.PromptLoader;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Sinks;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class DataAnalyst extends BaseAgent {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public DataAnalyst(ChatLanguageModel chatModel) {
        super(chatModel);
    }

    @Override
    public String getName() { return "DataAnalyst"; }

    @Override
    public void process(ResearchState state, Sinks.Many<SseEvent> sink) {
        if (state.getPhase() != ResearchPhase.ANALYZING) return;

        addThought(state, sink, "开始数据分析和知识图谱构建...");

        // Step 1: Data extraction from facts
        try {
            String factsText = state.getFacts().stream()
                .limit(20)
                .map(f -> "- " + f.getContent() + " [来源: " + f.getSourceName() + "]")
                .collect(Collectors.joining("\n"));

            if (!factsText.isBlank()) {
                String prompt = PromptLoader.load("analyst_data_extraction.txt", Map.of(
                    "query", state.getQuery(),
                    "content", factsText
                ));
                String response = callLlm(prompt);
                String jsonStr = JsonParser.extractJsonString(response);
                if (jsonStr != null) {
                    JsonNode result = objectMapper.readTree(jsonStr);
                    // Extract insights
                    JsonNode insightsNode = result.path("insights");
                    if (insightsNode.isArray()) {
                        insightsNode.forEach(i -> state.getInsights().add(i.asText()));
                    }
                    // Extract additional data points
                    JsonNode dpNode = result.path("data_points");
                    if (dpNode.isArray()) {
                        for (JsonNode dp : dpNode) {
                            DataPoint dataPoint = new DataPoint();
                            dataPoint.setId("dp_" + UUID.randomUUID().toString().substring(0, 8));
                            dataPoint.setName(dp.path("name").asText(""));
                            dataPoint.setValue(dp.path("value").asText(""));
                            dataPoint.setUnit(dp.path("unit").asText(""));
                            dataPoint.setYear(dp.path("year").isNull() ? null : dp.path("year").asInt());
                            dataPoint.setSource(dp.path("source").asText(""));
                            dataPoint.setConfidence(dp.path("confidence").asDouble(0.5));
                            state.getDataPoints().add(dataPoint);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("[{}] Data extraction failed: {}", getName(), e.getMessage());
        }

        // Step 2: Knowledge graph from facts
        try {
            String contentForKG = state.getFacts().stream()
                .limit(15)
                .map(Fact::getContent)
                .collect(Collectors.joining("\n"));

            if (!contentForKG.isBlank()) {
                String prompt = PromptLoader.load("analyst_knowledge_graph.txt", Map.of(
                    "query", state.getQuery(),
                    "content", contentForKG
                ));
                String response = callLlm(prompt);
                String jsonStr = JsonParser.extractJsonString(response);
                if (jsonStr != null) {
                    JsonNode result = objectMapper.readTree(jsonStr);
                    mergeKnowledgeGraph(state, result);
                }
            }
        } catch (Exception e) {
            log.error("[{}] Knowledge graph generation failed: {}", getName(), e.getMessage());
        }

        // Step 3: ECharts chart generation
        try {
            if (!state.getDataPoints().isEmpty()) {
                String dataText = state.getDataPoints().stream()
                    .limit(20)
                    .map(dp -> dp.getName() + ": " + dp.getValue() + " " + dp.getUnit() + " (" + dp.getYear() + ") [来源: " + dp.getSource() + "]")
                    .collect(Collectors.joining("\n"));

                String prompt = PromptLoader.load("analyst_chart_generation.txt", Map.of(
                    "query", state.getQuery(),
                    "data", dataText
                ));
                String response = callLlm(prompt);
                String jsonStr = JsonParser.extractJsonString(response);
                if (jsonStr != null) {
                    JsonNode result = objectMapper.readTree(jsonStr);
                    JsonNode chartsNode = result.path("charts");
                    if (chartsNode.isArray()) {
                        for (JsonNode cn : chartsNode) {
                            Chart chart = new Chart();
                            chart.setId(cn.path("id").asText("chart_" + UUID.randomUUID().toString().substring(0, 6)));
                            chart.setTitle(cn.path("title").asText(""));
                            chart.setSubtitle(cn.path("subtitle").asText(""));
                            chart.setChartType(cn.path("type").asText("bar"));
                            JsonNode optionNode = cn.path("echarts_option");
                            if (!optionNode.isMissingNode()) {
                                chart.setEchartsOption(objectMapper.convertValue(optionNode, Map.class));
                            }
                            state.getCharts().add(chart);

                            // Send chart event to frontend
                            addMessage(state, sink, "chart", Map.of(
                                "id", chart.getId(),
                                "title", chart.getTitle(),
                                "subtitle", chart.getSubtitle(),
                                "type", chart.getChartType(),
                                "echartsOption", chart.getEchartsOption()
                            ));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("[{}] Chart generation failed: {}", getName(), e.getMessage());
        }

        addThought(state, sink, String.format(
            "数据分析完成：提取 %d 个数据点，%d 条洞察，%d 个图表",
            state.getDataPoints().size(), state.getInsights().size(), state.getCharts().size()
        ));
    }

    @SuppressWarnings("unchecked")
    private void mergeKnowledgeGraph(ResearchState state, JsonNode kgNode) {
        Map<String, Object> graph = state.getKnowledgeGraph();
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) graph.computeIfAbsent("nodes", k -> new ArrayList<>());
        List<Map<String, Object>> edges = (List<Map<String, Object>>) graph.computeIfAbsent("edges", k -> new ArrayList<>());
        Set<String> existingNames = nodes.stream().map(n -> (String) n.get("name")).collect(Collectors.toSet());

        JsonNode nodesNode = kgNode.path("nodes");
        if (nodesNode.isArray()) {
            for (JsonNode n : nodesNode) {
                String name = n.path("name").asText("");
                if (!name.isBlank() && !existingNames.contains(name)) {
                    Map<String, Object> node = new HashMap<>();
                    node.put("id", n.path("id").asText("node_" + nodes.size()));
                    node.put("name", name);
                    node.put("type", n.path("type").asText("unknown"));
                    node.put("importance", n.path("importance").asInt(5));
                    nodes.add(node);
                    existingNames.add(name);
                }
            }
        }

        JsonNode edgesNode = kgNode.path("edges");
        if (edgesNode.isArray()) {
            for (JsonNode e : edgesNode) {
                Map<String, Object> edge = new HashMap<>();
                edge.put("source", e.path("source").asText(""));
                edge.put("target", e.path("target").asText(""));
                edge.put("relation", e.path("relation").asText(""));
                edges.add(edge);
            }
        }
    }
}
