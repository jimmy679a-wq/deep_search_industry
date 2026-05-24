package com.deepresearch.backend.workflow;

import com.deepresearch.backend.agent.*;
import com.deepresearch.backend.service.CheckpointService;
import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.Chart;
import com.deepresearch.common.model.ResearchState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 状态机工作流编排器 - 替代LangGraph
 * <p>
 * 工作流: INIT -> PLANNING -> RESEARCHING -> ANALYZING -> WRITING -> REVIEWING
 * -> [COMPLETED / REVISING -> REVIEWING / RE_RESEARCHING -> WRITING]
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResearchWorkflow {

    private final ChiefArchitect architect;
    private final DeepScout scout;
    private final DataAnalyst analyst;
    private final CodeWizard wizard;
    private final LeadWriter writer;
    private final CriticMaster critic;
    private final CheckpointService checkpointService;

    private static final ExecutorService virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();

    /**
     * Execute the research workflow, returning a Flux of SSE events.
     * Each agent pushes events to a shared Sinks.Many, which is merged into the output Flux.
     */
    public Flux<SseEvent> execute(ResearchState state) {
        Sinks.Many<SseEvent> sink = Sinks.many().multicast().onBackpressureBuffer();

        virtualThreadExecutor.submit(() -> {
            try {
                runWorkflow(state, sink);
            } catch (Exception e) {
                log.error("[Workflow] Fatal error in session {}: {}", state.getSessionId(), e.getMessage(), e);
                sink.tryEmitNext(new SseEvent("error",
                        Map.of("message", "工作流执行异常: " + e.getMessage()),
                        state.getSessionId()));
            } finally {
                sink.tryEmitComplete();
            }
        });

        return sink.asFlux();
    }

    private void runWorkflow(ResearchState state, Sinks.Many<SseEvent> sink) {
        log.info("[Workflow] Starting research for session {}, query: {}", state.getSessionId(), state.getQuery());

        sink.tryEmitNext(new SseEvent("phase",
                Map.of("phase", state.getPhase().name(), "iteration", state.getIteration()),
                state.getSessionId()));

        while (state.getPhase() != ResearchPhase.COMPLETED) {
            // Check for cancellation
            if (checkpointService.isCancelled(state.getSessionId())) {
                log.info("[Workflow] Session {} cancelled by user", state.getSessionId());
                checkpointService.savePersistent(state);
                sink.tryEmitNext(new SseEvent("cancelled",
                        Map.of("message", "研究已取消"),
                        state.getSessionId()));
                return;
            }

            // Safety: max iteration check
            if (state.getIteration() > state.getMaxIterations()) {
                log.warn("[Workflow] Max iterations ({}) reached for session {}", state.getMaxIterations(), state.getSessionId());
                state.setPhase(ResearchPhase.COMPLETED);
                break;
            }

            log.info("[Workflow] Session {} entering phase: {}", state.getSessionId(), state.getPhase());

            switch (state.getPhase()) {
                case INIT -> {
                    executePhase(state, sink, "PLANNING", () -> architect.process(state, sink));
                    // Architect sets outline/hypotheses, advance phase
                    if (state.getPhase() != ResearchPhase.COMPLETED) {
                        state.setPhase(ResearchPhase.RESEARCHING);
                    }
                }

                case PLANNING -> {
                    state.setPhase(ResearchPhase.RESEARCHING);
                }

                case RESEARCHING -> {
                    executePhase(state, sink, "RESEARCHING", () -> scout.process(state, sink));
                    state.setPhase(ResearchPhase.ANALYZING);
                }

                case RE_RESEARCHING -> {
                    executePhase(state, sink, "RE_RESEARCHING", () -> scout.process(state, sink));
                    state.setPhase(ResearchPhase.WRITING);
                }

                case ANALYZING -> {
                    executePhase(state, sink, "ANALYZING", () -> {
                        analyst.process(state, sink);
                        wizard.process(state, sink);
                    });
                    state.setPhase(ResearchPhase.WRITING);
                }

                case WRITING -> {
                    executePhase(state, sink, "WRITING", () -> writer.process(state, sink));
                    state.setPhase(ResearchPhase.REVIEWING);
                }

                case REVIEWING -> {
                    executePhase(state, sink, "REVIEWING", () -> critic.process(state, sink));
                    // Critic sets phase to COMPLETED, REVISING, or RE_RESEARCHING
                    // If critic didn't change it, force completion
                    if (state.getPhase() == ResearchPhase.REVIEWING) {
                        state.setPhase(ResearchPhase.COMPLETED);
                    }
                }

                case REVISING -> {
                    executePhase(state, sink, "REVISING", () -> writer.process(state, sink));
                    state.setPhase(ResearchPhase.REVIEWING);
                }

                default -> throw new IllegalStateException("Unknown phase: " + state.getPhase());
            }

            // Send phase transition event
            sink.tryEmitNext(new SseEvent("phase",
                    Map.of("phase", state.getPhase().name(), "iteration", state.getIteration()),
                    state.getSessionId()));
        }

        // Workflow completed
        log.info("[Workflow] Session {} completed. Report length: {}",
                state.getSessionId(),
                state.getFinalReport() != null ? state.getFinalReport().length() : 0);

        sink.tryEmitNext(new SseEvent("complete", Map.of(
                "report", state.getFinalReport() != null ? state.getFinalReport() : "",
                "qualityScore", state.getQualityScore(),
                "sessionId", state.getSessionId(),
                "charts", convertCharts(state.getCharts()),
                "references", state.getReferences()
        ), state.getSessionId()));

        checkpointService.markCompleted(state.getSessionId());
        checkpointService.savePersistent(state);
    }

    private void executePhase(ResearchState state, Sinks.Many<SseEvent> sink,
                              String phaseName, Runnable phaseLogic) {
        log.info("[Workflow] Session {} executing phase: {}", state.getSessionId(), phaseName);
        try {
            phaseLogic.run();
            checkpointService.save(state);
        } catch (Exception e) {
            log.error("[Workflow] Phase {} failed for session {}: {}", phaseName, state.getSessionId(), e.getMessage(), e);
            addError(sink, state, phaseName + " 阶段异常: " + e.getMessage());
        }
    }

    private void addError(Sinks.Many<SseEvent> sink, ResearchState state, String message) {
        sink.tryEmitNext(new SseEvent("error",
                Map.of("message", message),
                state.getSessionId()));
        state.getErrors().add(message);
    }

    private List<Map<String, Object>> convertCharts(List<Chart> charts) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Chart chart : charts) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", chart.getId());
            m.put("title", chart.getTitle());
            m.put("subtitle", chart.getSubtitle());
            m.put("type", chart.getChartType());
            m.put("echartsOption", chart.getEchartsOption());
            m.put("base64", chart.getBase64Image());
            m.put("description", chart.getDescription());
            result.add(m);
        }
        return result;
    }
}
