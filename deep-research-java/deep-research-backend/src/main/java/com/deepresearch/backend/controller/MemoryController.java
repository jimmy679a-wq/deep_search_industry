package com.deepresearch.backend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepresearch.backend.entity.ResearchCheckpoint;
import com.deepresearch.backend.entity.Session;
import com.deepresearch.backend.repository.ResearchCheckpointMapper;
import com.deepresearch.backend.repository.SessionMapper;
import com.deepresearch.backend.service.CheckpointService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/memory")
@RequiredArgsConstructor
public class MemoryController {

    private final SessionMapper sessionMapper;
    private final ResearchCheckpointMapper checkpointMapper;
    private final CheckpointService checkpointService;
    private final ObjectMapper objectMapper;

    @GetMapping("/list")
    public Mono<ResponseEntity<?>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "20") int limit) {
        return Mono.fromCallable(() -> {
            try {
                LambdaQueryWrapper<Session> wrapper = new LambdaQueryWrapper<Session>()
                        .orderByDesc(Session::getCreatedAt)
                        .last("LIMIT " + limit);
                if (status != null && !status.isBlank()) {
                    wrapper.eq(Session::getStatus, status);
                }
                List<Session> sessions = sessionMapper.selectList(wrapper);
                return ResponseEntity.ok(Map.of("sessions", sessions, "count", sessions.size()));
            } catch (Exception e) {
                log.error("List sessions failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }

    @GetMapping("/{sessionId}")
    public Mono<ResponseEntity<?>> detail(@PathVariable("sessionId") String sessionId) {
        return Mono.fromCallable(() -> {
            try {
                Session session = sessionMapper.selectById(sessionId);
                if (session == null) {
                    return ResponseEntity.notFound().build();
                }

                // Get latest checkpoint state
                Map<String, Object> checkpointInfo = null;
                try {
                    var state = checkpointService.restore(sessionId);
                    if (state != null) {
                        checkpointInfo = Map.<String, Object>of(
                                "phase", state.getPhase() != null ? state.getPhase().name() : "UNKNOWN",
                                "iteration", state.getIteration(),
                                "qualityScore", state.getQualityScore(),
                                "factsCount", state.getFacts() != null ? state.getFacts().size() : 0,
                                "chartsCount", state.getCharts() != null ? state.getCharts().size() : 0,
                                "hasFinalReport", state.getFinalReport() != null,
                                "finalReport", state.getFinalReport() != null ? state.getFinalReport() : "");
                    }
                } catch (Exception e) {
                    log.debug("No checkpoint found for session {}: {}", sessionId, e.getMessage());
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("session", session);
                result.put("checkpoint", checkpointInfo);
                return ResponseEntity.ok(result);
            } catch (Exception e) {
                log.error("Get session detail failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }

    @DeleteMapping("/{sessionId}")
    public Mono<ResponseEntity<?>> delete(@PathVariable("sessionId") String sessionId) {
        return Mono.fromCallable(() -> {
            try {
                sessionMapper.deleteById(sessionId);
                // Delete checkpoints
                checkpointMapper.delete(new LambdaQueryWrapper<ResearchCheckpoint>()
                        .eq(ResearchCheckpoint::getSessionId, sessionId));
                return ResponseEntity.ok(Map.of("message", "已删除"));
            } catch (Exception e) {
                log.error("Delete session failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }
}
