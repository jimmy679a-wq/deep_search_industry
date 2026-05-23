package com.deepresearch.backend.agent;

import com.deepresearch.backend.util.PromptLoader;
import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.Hypothesis;
import com.deepresearch.common.model.ResearchState;
import com.deepresearch.common.model.Section;
import com.deepresearch.common.util.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Sinks;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class ChiefArchitect extends BaseAgent {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public ChiefArchitect(ChatLanguageModel chatModel) {
        super(chatModel);
    }

    @Override
    public String getName() {
        return "ChiefArchitect";
    }

    @Override
    public void process(ResearchState state, Sinks.Many<SseEvent> sink) {
        if (state.getPhase() != ResearchPhase.INIT) {
            return;
        }

        addThought(state, sink, "正在分析研究课题，生成研究大纲和研究假设...");

        String query = state.getQuery();
        int maxRetries = 3;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String prompt = PromptLoader.load("architect_planning.txt", Map.of("query", query));
                String response = callLlm(prompt);
                log.info("[{}] LLM response received (attempt {})", getName(), attempt);

                String jsonStr = JsonParser.extractJsonString(response);
                if (jsonStr == null) {
                    log.warn("[{}] Failed to extract JSON on attempt {}/{}", getName(), attempt, maxRetries);
                    continue;
                }

                JsonNode jsonNode = objectMapper.readTree(jsonStr);

                // Extract outline sections
                List<Section> sections = convertFlatToOutline(jsonNode);
                state.setOutline(sections);

                // Extract hypotheses
                List<Hypothesis> hypotheses = extractHypotheses(jsonNode);
                state.setHypotheses(hypotheses);

                // Extract research questions
                List<String> questions = extractQuestions(jsonNode);
                state.setResearchQuestions(questions);

                // Extract key entities from section titles
                List<String> entities = sections.stream()
                        .map(Section::getTitle)
                        .collect(Collectors.toList());
                state.setKeyEntities(entities);

                addThought(state, sink, String.format(
                    "研究大纲生成完成：共 %d 个章节，%d 个研究假设，%d 个核心问题",
                    sections.size(), hypotheses.size(), questions.size()
                ));

                // Send outline details
                addMessage(state, sink, "outline", Map.of(
                    "sections", sections.stream().map(s -> Map.of(
                        "id", s.getId(),
                        "title", s.getTitle(),
                        "description", s.getDescription(),
                        "searchQueries", s.getSearchQueries()
                    )).collect(Collectors.toList()),
                    "hypotheses", hypotheses.stream().map(h -> Map.of(
                        "id", h.getId(),
                        "content", h.getContent()
                    )).collect(Collectors.toList())
                ));

                log.info("[{}] Planning completed: {} sections, {} hypotheses",
                        getName(), sections.size(), hypotheses.size());
                return;

            } catch (Exception e) {
                log.error("[{}] Planning failed on attempt {}/{}: {}", getName(), attempt, maxRetries, e.getMessage());
                if (attempt == maxRetries) {
                    addError(state, sink, "大纲生成失败: " + e.getMessage());
                    // Create a minimal default outline
                    state.setOutline(createDefaultOutline());
                    state.setHypotheses(new ArrayList<>());
                    state.setResearchQuestions(List.of(query));
                }
            }
        }
    }

    private List<Section> convertFlatToOutline(JsonNode jsonNode) {
        List<Section> sections = new ArrayList<>();
        for (int i = 1; ; i++) {
            String titleKey = "sec_" + i + "_title";
            if (!jsonNode.has(titleKey) || jsonNode.get(titleKey).asText().isBlank()) {
                break;
            }

            Section section = new Section();
            section.setId("sec_" + i);
            section.setTitle(jsonNode.get(titleKey).asText().trim());

            String descKey = "sec_" + i + "_desc";
            section.setDescription(jsonNode.path(descKey).asText("").trim());

            String queryKey = "sec_" + i + "_query";
            String queryStr = jsonNode.path(queryKey).asText("");
            List<String> queries = Arrays.stream(queryStr.split("[,;，；]"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
            if (queries.isEmpty()) {
                queries = List.of(section.getTitle());
            }
            section.setSearchQueries(queries);
            section.setSectionType("mixed");
            section.setRequiresData(true);
            section.setRequiresChart(true);
            section.setPriority(i);
            section.setStatus("pending");

            sections.add(section);
        }
        return sections;
    }

    private List<Hypothesis> extractHypotheses(JsonNode jsonNode) {
        List<Hypothesis> hypotheses = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            String key = "hypothesis_" + i;
            if (jsonNode.has(key) && !jsonNode.get(key).asText().isBlank()) {
                Hypothesis h = new Hypothesis();
                h.setId("h_" + i);
                h.setContent(jsonNode.get(key).asText().trim());
                h.setStatus("unverified");
                h.setEvidenceFor(new ArrayList<>());
                h.setEvidenceAgainst(new ArrayList<>());
                hypotheses.add(h);
            }
        }
        return hypotheses;
    }

    private List<String> extractQuestions(JsonNode jsonNode) {
        String questionsStr = jsonNode.path("questions").asText("");
        if (questionsStr.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(questionsStr.split("[;；]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private List<Section> createDefaultOutline() {
        Section section = new Section();
        section.setId("sec_1");
        section.setTitle("综合分析");
        section.setDescription("对研究课题进行综合分析");
        section.setSearchQueries(List.of("研究课题"));
        section.setSectionType("mixed");
        section.setRequiresData(true);
        section.setRequiresChart(false);
        section.setPriority(1);
        section.setStatus("pending");
        return List.of(section);
    }
}
