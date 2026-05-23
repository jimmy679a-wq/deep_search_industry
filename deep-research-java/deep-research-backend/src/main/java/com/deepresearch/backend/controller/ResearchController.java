package com.deepresearch.backend.controller;

import com.deepresearch.backend.entity.Session;
import com.deepresearch.backend.repository.SessionMapper;
import com.deepresearch.backend.service.CheckpointService;
import com.deepresearch.backend.workflow.ResearchWorkflow;
import com.deepresearch.common.dto.request.ResearchStartRequest;
import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.enums.ResearchPhase;
import com.deepresearch.common.model.ResearchState;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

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
            return Flux.error(new IllegalArgumentException("未找到检查点: " + sessionId));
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
