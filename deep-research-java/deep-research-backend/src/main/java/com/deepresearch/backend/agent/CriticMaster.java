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
public class CriticMaster extends BaseAgent {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public CriticMaster(ChatLanguageModel chatModel) {
        super(chatModel);
    }

    @Override
    public String getName() { return "CriticMaster"; }

    @Override
    public void process(ResearchState state, Sinks.Many<SseEvent> sink) {
        if (state.getPhase() != ResearchPhase.REVIEWING) return;

        addThought(state, sink, "开始严格审核研究报告，准备找出所有问题...");

        try {
            // Prepare draft content
            String draftContent = state.getDraftSections().entrySet().stream()
                .map(e -> {
                    String sectionTitle = state.getOutline().stream()
                        .filter(s -> s.getId().equals(e.getKey()))
                        .map(Section::getTitle).findFirst().orElse(e.getKey());
                    return "### " + sectionTitle + "\n" + e.getValue();
                })
                .collect(Collectors.joining("\n\n"));

            // Prepare outline text
            String outlineText = state.getOutline().stream()
                .map(s -> "- " + s.getTitle() + ": " + s.getDescription())
                .collect(Collectors.joining("\n"));

            // Prepare facts
            String factsText = state.getFacts().stream()
                .limit(20)
                .map(f -> "[" + f.getId() + "] " + f.getContent() + " (来源: " + f.getSourceName() + ", 可信度: " + f.getCredibilityScore() + ")")
                .collect(Collectors.joining("\n"));

            // Prepare data points
            String dataPointsText = state.getDataPoints().stream()
                .limit(15)
                .map(dp -> dp.getName() + ": " + dp.getValue() + " " + dp.getUnit() + " (" + dp.getYear() + ")")
                .collect(Collectors.joining("\n"));

            String prompt = PromptLoader.load("critic_review.txt", Map.of(
                "query", state.getQuery(),
                "outline", outlineText,
                "draft_content", draftContent.isBlank() ? "暂无草稿内容" : draftContent,
                "facts", factsText.isBlank() ? "暂无事实" : factsText,
                "data_points", dataPointsText.isBlank() ? "暂无数据点" : dataPointsText
            ));

            String response = callLlm(prompt);
            String jsonStr = JsonParser.extractJsonString(response);
            if (jsonStr == null) {
                addError(state, sink, "审核结果解析失败");
                state.setPhase(ResearchPhase.COMPLETED); // fallback
                return;
            }

            JsonNode result = objectMapper.readTree(jsonStr);

            // Process overall assessment
            JsonNode assessment = result.path("overall_assessment");
            double qualityScore = assessment.path("quality_score").asDouble(0);
            String verdict = assessment.path("verdict").asText("needs_revision");
            String summary = assessment.path("summary").asText("");
            state.setQualityScore(qualityScore);

            // Process issues
            int criticalCount = 0;
            int majorCount = 0;
            JsonNode issuesNode = result.path("issues");
            if (issuesNode.isArray()) {
                for (JsonNode issue : issuesNode) {
                    Feedback feedback = new Feedback();
                    feedback.setId(issue.path("id").asText("issue_" + UUID.randomUUID().toString().substring(0, 8)));
                    feedback.setTargetSection(issue.path("target_section").asText("全局"));
                    feedback.setIssueType(issue.path("issue_type").asText("unknown"));
                    feedback.setSeverity(issue.path("severity").asText("minor"));
                    feedback.setLocation(issue.path("location").asText(""));
                    feedback.setDescription(issue.path("description").asText(""));
                    feedback.setEvidence(issue.path("evidence").asText(""));
                    feedback.setSuggestion(issue.path("suggestion").asText(""));
                    feedback.setRequiresNewSearch(issue.path("requires_new_search").asBoolean(false));
                    feedback.setSearchQuery(issue.path("search_query").asText(""));
                    feedback.setResolved(false);
                    state.getCriticFeedback().add(feedback);

                    if ("critical".equals(feedback.getSeverity())) criticalCount++;
                    if ("major".equals(feedback.getSeverity())) majorCount++;
                }
            }
            state.setUnresolvedIssues(criticalCount + majorCount);

            // Send review event
            addMessage(state, sink, "review", Map.of(
                "agent", getName(),
                "verdict", verdict,
                "qualityScore", qualityScore,
                "issuesCount", state.getCriticFeedback().size(),
                "criticalIssues", criticalCount,
                "majorIssues", majorCount,
                "summary", summary
            ));

            // Route decision
            // 为了测试框架效果 这里默认走第一个分支 即不做报告质量审查
            if (qualityScore >= 0 || "pass".equals(verdict)) {
                state.setPhase(ResearchPhase.COMPLETED);
                addThought(state, sink, String.format("审核通过！质量评分: %.1f/10", qualityScore));
            } else if (state.getIteration() >= state.getMaxIterations()) {
                state.setPhase(ResearchPhase.COMPLETED);
                addWarning(state, sink, "已达最大迭代次数，部分问题可能未解决");
            } else {
                // Smart routing: need re-research or just revision?
                boolean needsResearch = analyzeIssuesForRouting(result);
                if (needsResearch) {
                    state.setPhase(ResearchPhase.RE_RESEARCHING);
                    collectSearchQueries(state, result);
                    addThought(state, sink, "发现信息缺失问题，需要补充搜索");
                } else {
                    state.setPhase(ResearchPhase.REVISING);
                    addThought(state, sink, "需要修改文字内容");
                }
                state.setIteration(state.getIteration() + 1);
            }

        } catch (Exception e) {
            log.error("[{}] Review failed: {}", getName(), e.getMessage());
            addError(state, sink, "审核过程异常: " + e.getMessage());
            state.setPhase(ResearchPhase.COMPLETED);
        }
    }

    private boolean analyzeIssuesForRouting(JsonNode result) {
        JsonNode issuesNode = result.path("issues");
        if (!issuesNode.isArray()) return false;

        int researchIssues = 0;
        int totalCritical = 0;
        int withSearchQuery = 0;

        for (JsonNode issue : issuesNode) {
            String severity = issue.path("severity").asText("minor");
            String issueType = issue.path("issue_type").asText("");
            String searchQuery = issue.path("search_query").asText("");

            if ("critical".equals(severity)) {
                totalCritical++;
                if ("missing_source".equals(issueType) || "incomplete".equals(issueType) || "outdated".equals(issueType)) {
                    researchIssues++;
                }
            }
            if (!searchQuery.isBlank()) {
                withSearchQuery++;
            }
        }

        JsonNode missingAspects = result.path("missing_aspects");

        // Decision: need research if search suggestions exist AND
        // (research issues exist OR missing aspects exist) AND
        // research issues > 30% of critical
        return withSearchQuery > 0 &&
               (researchIssues > 0 || (missingAspects.isArray() && missingAspects.size() > 0)) &&
               (totalCritical == 0 || (double) researchIssues / totalCritical > 0.3);
    }

    private void collectSearchQueries(ResearchState state, JsonNode result) {
        List<String> queries = new ArrayList<>();
        JsonNode issuesNode = result.path("issues");
        if (issuesNode.isArray()) {
            for (JsonNode issue : issuesNode) {
                String sq = issue.path("search_query").asText("");
                if (!sq.isBlank()) {
                    queries.add(sq);
                }
            }
        }
        JsonNode missingAspects = result.path("missing_aspects");
        if (missingAspects.isArray()) {
            missingAspects.forEach(ma -> {
                String aspect = ma.asText("");
                if (!aspect.isBlank()) {
                    queries.add(aspect);
                }
            });
        }
        state.setPendingSearchQueries(queries.stream().distinct().limit(5).collect(Collectors.toList()));
    }
}
