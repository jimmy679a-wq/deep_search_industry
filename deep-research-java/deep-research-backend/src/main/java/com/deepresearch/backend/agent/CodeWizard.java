package com.deepresearch.backend.agent;

import com.deepresearch.backend.service.CodeExecutionService;
import com.deepresearch.backend.util.PromptLoader;
import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.Chart;
import com.deepresearch.common.model.ResearchState;
import com.deepresearch.common.util.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Sinks;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class CodeWizard extends BaseAgent {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final int MAX_FIX_RETRIES = 3;

    private final CodeExecutionService codeExecutionService;

    public CodeWizard(ChatLanguageModel chatModel, CodeExecutionService codeExecutionService) {
        super(chatModel);
        this.codeExecutionService = codeExecutionService;
    }

    @Override
    public String getName() { return "CodeWizard"; }

    @Override
    public void process(ResearchState state, Sinks.Many<SseEvent> sink) {
        if (state.getPhase() != ResearchPhase.ANALYZING) return;

        if (state.getDataPoints().isEmpty()) {
            addThought(state, sink, "无可用数据点，跳过代码分析");
            return;
        }

        addThought(state, sink, "正在生成并执行数据分析代码...");

        try {
            String dataPointsText = state.getDataPoints().stream()
                .limit(15)
                .map(dp -> String.format("{\"name\":\"%s\", \"value\":\"%s\", \"unit\":\"%s\", \"year\":%s}",
                    dp.getName(), dp.getValue(), dp.getUnit(), dp.getYear()))
                .collect(Collectors.joining(", "));

            String prompt = PromptLoader.load("wizard_analysis.txt", Map.of(
                "query", state.getQuery(),
                "data_points", "[" + dataPointsText + "]"
            ));

            String response = callLlm(prompt);
            String jsonStr = JsonParser.extractJsonString(response);
            if (jsonStr == null) {
                addWarning(state, sink, "代码生成失败，无法解析LLM响应");
                return;
            }

            JsonNode result = objectMapper.readTree(jsonStr);
            String code = result.path("code").asText("");

            if (code.isBlank()) {
                addWarning(state, sink, "LLM未生成有效代码");
                return;
            }

            // Execute with self-healing retry
            CodeExecutionService.ExecutionResult execResult = executeWithSelfHealing(code, state, sink);

            Map<String, Object> execution = new HashMap<>();
            execution.put("code", code);
            execution.put("analysis_plan", result.path("analysis_plan").asText(""));
            execution.put("status", execResult.isSuccess() ? "success" : "failed");

            if (execResult.isSuccess()) {
                execution.put("stdout", execResult.getStdout() != null ? execResult.getStdout() : "");

                if (execResult.getChartBase64() != null) {
                    execution.put("chart_base64", execResult.getChartBase64());

                    // Create Chart object from Python-generated image
                    Chart chart = new Chart();
                    chart.setId("chart_py_" + UUID.randomUUID().toString().substring(0, 6));
                    chart.setTitle("数据分析图表");
                    chart.setChartType("image");
                    chart.setBase64Image(execResult.getChartBase64());
                    chart.setDescription(result.path("expected_outputs").isArray()
                        ? result.path("expected_outputs").get(0).asText("Python生成图表")
                        : "Python生成图表");
                    state.getCharts().add(chart);

                    addMessage(state, sink, "chart", Map.of(
                        "id", chart.getId(),
                        "title", chart.getTitle(),
                        "type", "image",
                        "base64", execResult.getChartBase64(),
                        "description", chart.getDescription()
                    ));
                }

                addThought(state, sink, "数据分析代码执行成功");
            } else {
                execution.put("error", execResult.getError());
                addWarning(state, sink, "代码执行失败: " + execResult.getError());
            }

            state.getCodeExecutions().add(execution);

        } catch (Exception e) {
            log.error("[{}] Code generation failed: {}", getName(), e.getMessage());
            addWarning(state, sink, "代码生成异常: " + e.getMessage());
        }
    }

    /**
     * 带自愈的代码执行：失败时调用LLM修复，最多重试MAX_FIX_RETRIES次
     */
    private CodeExecutionService.ExecutionResult executeWithSelfHealing(
            String code, ResearchState state, Sinks.Many<SseEvent> sink) {

        CodeExecutionService.ExecutionResult result = codeExecutionService.execute(code);
        if (result.isSuccess()) return result;

        for (int attempt = 1; attempt <= MAX_FIX_RETRIES; attempt++) {
            log.info("[{}] Code execution failed, fix attempt {}/{}", getName(), attempt, MAX_FIX_RETRIES);
            addThought(state, sink, "代码执行失败，正在尝试自动修复 (" + attempt + "/" + MAX_FIX_RETRIES + ")...");

            try {
                String fixPrompt = PromptLoader.load("wizard_code_fix.txt", Map.of(
                    "code", code,
                    "error", result.getError() != null ? result.getError() : "未知错误",
                    "stdout", result.getStdout() != null ? result.getStdout() : ""
                ));

                String fixResponse = callLlm(fixPrompt);
                String fixJsonStr = JsonParser.extractJsonString(fixResponse);
                if (fixJsonStr == null) continue;

                JsonNode fixResult = objectMapper.readTree(fixJsonStr);
                String fixedCode = fixResult.path("fixed_code").asText("");
                if (fixedCode.isBlank()) continue;

                log.info("[{}] Fix description: {}", getName(), fixResult.path("fix_description").asText(""));
                code = fixedCode;
                result = codeExecutionService.execute(fixedCode);
                if (result.isSuccess()) {
                    addThought(state, sink, "代码自动修复成功");
                    return result;
                }

            } catch (Exception e) {
                log.error("[{}] Fix attempt {} failed: {}", getName(), attempt, e.getMessage());
            }
        }

        return result;
    }
}
