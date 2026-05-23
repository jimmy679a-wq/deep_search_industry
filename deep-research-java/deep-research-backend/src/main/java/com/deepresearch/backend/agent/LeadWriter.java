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
public class LeadWriter extends BaseAgent {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public LeadWriter(ChatLanguageModel chatModel) {
        super(chatModel);
    }

    @Override
    public String getName() { return "LeadWriter"; }

    @Override
    public void process(ResearchState state, Sinks.Many<SseEvent> sink) {
        if (state.getPhase() == ResearchPhase.WRITING) {
            writeReport(state, sink);
        } else if (state.getPhase() == ResearchPhase.REVISING) {
            reviseReport(state, sink);
        }
    }

    private void writeReport(ResearchState state, Sinks.Many<SseEvent> sink) {
        addThought(state, sink, "开始撰写研究报告...");

        // Write each section
        for (Section section : state.getOutline()) {
            try {
                writeSection(state, sink, section);
            } catch (Exception e) {
                log.error("[{}] Failed to write section {}: {}", getName(), section.getTitle(), e.getMessage());
            }
        }

        // Synthesize final report
        try {
            synthesizeReport(state, sink);
        } catch (Exception e) {
            log.error("[{}] Report synthesis failed: {}", getName(), e.getMessage());
            addError(state, sink, "报告合成失败: " + e.getMessage());
        }
    }

    private void writeSection(ResearchState state, Sinks.Many<SseEvent> sink, Section section) throws Exception {
        addThought(state, sink, "正在撰写章节: " + section.getTitle());

        // Gather related facts
        String factsText = state.getFacts().stream()
            .filter(f -> f.getRelatedSections() != null && f.getRelatedSections().contains(section.getId()))
            .limit(10)
            .map(f -> "- " + f.getContent() + " [来源: " + f.getSourceName() + "](" + f.getSourceUrl() + ")")
            .collect(Collectors.joining("\n"));

        // Gather related data points
        String dataPointsText = state.getDataPoints().stream()
            .limit(10)
            .map(dp -> dp.getName() + ": " + dp.getValue() + " " + dp.getUnit() + " (" + dp.getYear() + ")")
            .collect(Collectors.joining("\n"));

        // Gather insights
        String insightsText = String.join("\n", state.getInsights());

        // Chart info
        String chartsInfo = state.getCharts().stream()
            .map(c -> "![ " + c.getTitle() + "](" + c.getId() + ")")
            .collect(Collectors.joining("\n"));

        String prompt = PromptLoader.load("writer_section.txt", Map.of(
            "query", state.getQuery(),
            "section_title", section.getTitle(),
            "section_description", section.getDescription() != null ? section.getDescription() : "",
            "section_type", section.getSectionType() != null ? section.getSectionType() : "mixed",
            "facts", factsText.isBlank() ? "暂无相关事实" : factsText,
            "data_points", dataPointsText.isBlank() ? "暂无相关数据" : dataPointsText,
            "insights", insightsText.isBlank() ? "暂无洞察" : insightsText,
            "charts_info", chartsInfo.isBlank() ? "暂无相关图表" : chartsInfo
        ));

        String response = callLlm(prompt);
        String jsonStr = JsonParser.extractJsonString(response);
        if (jsonStr != null) {
            JsonNode result = objectMapper.readTree(jsonStr);
            String content = result.path("content").asText("");
            if (!content.isBlank()) {
                state.getDraftSections().put(section.getId(), content);

                // Extract citations
                JsonNode citations = result.path("citations");
                if (citations.isArray()) {
                    for (JsonNode c : citations) {
                        Reference ref = new Reference();
                        ref.setId(state.getReferences().size() + 1);
                        ref.setTitle(c.path("source").asText(""));
                        ref.setUrl(c.path("url").asText(""));
                        state.getReferences().add(ref);
                    }
                }
            }
        }
    }

    private void synthesizeReport(ResearchState state, Sinks.Many<SseEvent> sink) throws Exception {
        addThought(state, sink, "正在整合各章节生成最终报告...");

        // Build sections content
        StringBuilder sectionsContent = new StringBuilder();
        for (Section section : state.getOutline()) {
            String content = state.getDraftSections().getOrDefault(section.getId(), "");
            sectionsContent.append("## ").append(section.getTitle()).append("\n\n");
            sectionsContent.append(content).append("\n\n");
        }

        // Build sources
        String allSources = state.getReferences().stream()
            .map(r -> "- [" + r.getTitle() + "](" + r.getUrl() + ")")
            .collect(Collectors.joining("\n"));

        String prompt = PromptLoader.load("writer_synthesis.txt", Map.of(
            "query", state.getQuery(),
            "sections_content", sectionsContent.toString(),
            "all_sources", allSources.isBlank() ? "暂无引用来源" : allSources
        ));

        String response = callLlm(prompt);
        String jsonStr = JsonParser.extractJsonString(response);
        if (jsonStr != null) {
            JsonNode result = objectMapper.readTree(jsonStr);
            String fullReport = result.path("full_report").asText("");
            if (!fullReport.isBlank()) {
                state.setFinalReport(fullReport);
            }

            // Update references
            JsonNode refs = result.path("references");
            if (refs.isArray()) {
                List<Reference> newRefs = new ArrayList<>();
                for (JsonNode r : refs) {
                    Reference ref = new Reference();
                    ref.setId(r.path("id").asInt(newRefs.size() + 1));
                    ref.setTitle(r.path("title").asText(""));
                    ref.setUrl(r.path("url").asText(""));
                    ref.setAuthor(r.path("author").asText(""));
                    ref.setDate(r.path("date").asText(""));
                    newRefs.add(ref);
                }
                if (!newRefs.isEmpty()) {
                    state.setReferences(newRefs);
                }
            }
        }

        addThought(state, sink, "报告撰写完成");
    }

    private void reviseReport(ResearchState state, Sinks.Many<SseEvent> sink) {
        addThought(state, sink, "根据审核反馈修订报告...");

        String feedbackText = state.getCriticFeedback().stream()
            .filter(f -> !f.isResolved())
            .map(f -> "[" + f.getSeverity() + "] " + f.getDescription() + " - 建议: " + f.getSuggestion())
            .collect(Collectors.joining("\n"));

        if (feedbackText.isBlank()) {
            addThought(state, sink, "无待解决的审核问题，跳过修订");
            return;
        }

        try {
            String prompt = PromptLoader.load("writer_revision.txt", Map.of(
                "original_content", state.getFinalReport() != null ? state.getFinalReport() : "",
                "feedback", feedbackText,
                "new_info", "无"
            ));

            String response = callLlm(prompt);
            String jsonStr = JsonParser.extractJsonString(response);
            if (jsonStr != null) {
                JsonNode result = objectMapper.readTree(jsonStr);
                String revisedContent = result.path("revised_content").asText("");
                if (!revisedContent.isBlank()) {
                    state.setFinalReport(revisedContent);
                }

                JsonNode addressed = result.path("addressed_issues");
                if (addressed.isArray()) {
                    Set<String> addressedIds = new HashSet<>();
                    addressed.forEach(a -> addressedIds.add(a.asText()));
                    state.getCriticFeedback().stream()
                        .filter(f -> addressedIds.contains(f.getId()))
                        .forEach(f -> f.setResolved(true));
                }
            }

            addThought(state, sink, "报告修订完成");
        } catch (Exception e) {
            log.error("[{}] Report revision failed: {}", getName(), e.getMessage());
            addError(state, sink, "报告修订失败: " + e.getMessage());
        }
    }
}
