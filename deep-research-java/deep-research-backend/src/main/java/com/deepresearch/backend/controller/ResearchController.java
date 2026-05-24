package com.deepresearch.backend.controller;

import com.deepresearch.backend.entity.Session;
import com.deepresearch.backend.repository.SessionMapper;
import com.deepresearch.backend.service.CheckpointService;
import com.deepresearch.backend.workflow.ResearchWorkflow;
import com.deepresearch.common.dto.request.ResearchStartRequest;
import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.Chart;
import com.deepresearch.common.model.ResearchState;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/research")
@RequiredArgsConstructor
public class ResearchController {

    private final ResearchWorkflow workflow;
    private final CheckpointService checkpointService;
    private final SessionMapper sessionMapper;
    private final ObjectMapper objectMapper;

    /**
     * Start a new research session. Returns SSE stream.
     */
    @PostMapping(value = "/start", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<SseEvent> startResearch(@RequestBody ResearchStartRequest request) {
        String sessionId = "sess_" + UUID.randomUUID().toString().substring(0, 12);

        ResearchState state = new ResearchState();
        state.setQuery(request.getQuery());
        state.setSessionId(sessionId);
        state.setSearchWeb(request.isSearchWeb());
        state.setSearchLocal(request.isSearchLocal());
        state.setSelectedKbId(request.getSelectedKbId());
        state.setPhase(ResearchPhase.INIT);
        state.setMaxIterations(3);

        // Persist session record
        try {
            Session session = new Session();
            session.setId(sessionId);
            session.setUserId(1L); // TODO: get from auth context
            session.setQuery(request.getQuery());
            session.setStatus("running");
            session.setCreatedAt(LocalDateTime.now());
            sessionMapper.insert(session);
        } catch (Exception e) {
            log.warn("Failed to persist session: {}", e.getMessage());
        }

        log.info("Starting research session {}, query: {}", sessionId, request.getQuery());
        return workflow.execute(state);
    }

    /**
     * Cancel a running research session.
     */
    @PostMapping("/cancel/{sessionId}")
    public ResponseEntity<Map<String, Object>> cancelResearch(@PathVariable("sessionId") String sessionId) {
        checkpointService.markCancelled(sessionId);

        // Update session status
        try {
            Session session = sessionMapper.selectById(sessionId);
            if (session != null) {
                session.setStatus("cancelled");
                session.setCompletedAt(LocalDateTime.now());
                sessionMapper.updateById(session);
            }
        } catch (Exception e) {
            log.warn("Failed to update session status: {}", e.getMessage());
        }

        log.info("Session {} cancelled", sessionId);
        return ResponseEntity.ok(Map.of("message", "研究已取消", "sessionId", sessionId));
    }

    /**
     * Resume a research session from checkpoint.
     */
    @PostMapping(value = "/resume/{sessionId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<SseEvent> resumeResearch(@PathVariable("sessionId") String sessionId) {
        ResearchState state = checkpointService.restore(sessionId);
        if (state == null) {
            log.warn("No checkpoint found for session {}", sessionId);
            return Flux.just(
                new SseEvent("error", Map.of("message", "未找到该会话的检查点，可能已过期或已完成"), sessionId)
            );
        }

        log.info("Resuming research session {} from phase {}", sessionId, state.getPhase());
        return workflow.execute(state);
    }

    /**
     * Get checkpoint status for a session.
     */
    @GetMapping("/checkpoint/{sessionId}")
    public ResponseEntity<Map<String, Object>> getCheckpoint(@PathVariable("sessionId") String sessionId) {
        ResearchState state = checkpointService.restore(sessionId);
        if (state == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(Map.of(
                "sessionId", state.getSessionId(),
                "query", state.getQuery(),
                "phase", state.getPhase().name(),
                "iteration", state.getIteration(),
                "qualityScore", state.getQualityScore(),
                "factsCount", state.getFacts().size(),
                "chartsCount", state.getCharts().size(),
                "hasReport", state.getFinalReport() != null
        ));
    }

    /**
     * Load a completed/cancelled session's report data for viewing.
     */
    @GetMapping("/load/{sessionId}")
    public ResponseEntity<Map<String, Object>> loadSession(@PathVariable("sessionId") String sessionId) {
        // Try checkpoint first
        ResearchState state = checkpointService.restore(sessionId);
        if (state != null && state.getFinalReport() != null) {
            return ResponseEntity.ok(buildSessionResponse(state));
        }

        // No checkpoint or no report — return session info with empty data
        Session session = sessionMapper.selectById(sessionId);
        if (session == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(Map.of(
                "sessionId", session.getId(),
                "query", session.getQuery() != null ? session.getQuery() : "",
                "status", session.getStatus() != null ? session.getStatus() : "",
                "finalReport", "",
                "charts", List.of(),
                "qualityScore", 0,
                "references", List.of()
        ));
    }

    private Map<String, Object> buildSessionResponse(ResearchState state) {
        List<Map<String, Object>> charts = state.getCharts().stream().map(c -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getId());
            m.put("title", c.getTitle());
            m.put("subtitle", c.getSubtitle());
            m.put("type", c.getChartType());
            m.put("echartsOption", c.getEchartsOption());
            m.put("base64", c.getBase64Image());
            m.put("description", c.getDescription());
            return m;
        }).collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("sessionId", state.getSessionId());
        result.put("query", state.getQuery());
        result.put("finalReport", state.getFinalReport());
        result.put("charts", charts);
        result.put("qualityScore", state.getQualityScore());
        result.put("references", state.getReferences());
        return result;
    }

    /**
     * List all sessions for the current user.
     */
    @GetMapping("/sessions")
    public ResponseEntity<?> listSessions() {
        try {
            var sessions = sessionMapper.selectList(null);
            return ResponseEntity.ok(sessions);
        } catch (Exception e) {
            log.error("Failed to list sessions: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", "获取会话列表失败"));
        }
    }
}
