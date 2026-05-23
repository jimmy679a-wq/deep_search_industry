package com.deepresearch.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepresearch.backend.entity.ResearchCheckpoint;
import com.deepresearch.backend.repository.ResearchCheckpointMapper;
import com.deepresearch.common.model.ResearchState;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CheckpointService {

    private final StringRedisTemplate redisTemplate;
    private final ResearchCheckpointMapper checkpointMapper;
    private final ObjectMapper objectMapper;

    private static final String CHECKPOINT_PREFIX = "checkpoint:";
    private static final String STATUS_PREFIX = "session:";
    private static final String STATUS_SUFFIX = ":status";
    private static final long REDIS_TTL_HOURS = 24;

    public void save(ResearchState state) {
        String key = CHECKPOINT_PREFIX + state.getSessionId();
        try {
            String json = objectMapper.writeValueAsString(state);
            redisTemplate.opsForValue().set(key, json, REDIS_TTL_HOURS, TimeUnit.HOURS);
            log.debug("Checkpoint saved for session {}", state.getSessionId());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize state for session {}", state.getSessionId(), e);
        }
    }

    public void savePersistent(ResearchState state) {
        // Save to Redis
        save(state);
        // Also save to PostgreSQL
        try {
            String json = objectMapper.writeValueAsString(state);
            ResearchCheckpoint checkpoint = new ResearchCheckpoint();
            checkpoint.setSessionId(state.getSessionId());
            checkpoint.setPhase(state.getPhase().name());
            checkpoint.setStateJson(json);
            checkpoint.setCreatedAt(LocalDateTime.now());
            checkpointMapper.insert(checkpoint);
            log.info("Persistent checkpoint saved for session {}", state.getSessionId());
        } catch (JsonProcessingException e) {
            log.error("Failed to persist checkpoint for session {}", state.getSessionId(), e);
        }
    }

    public ResearchState restore(String sessionId) {
        // Try Redis first
        String key = CHECKPOINT_PREFIX + sessionId;
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                return objectMapper.readValue(json, ResearchState.class);
            }
        } catch (Exception e) {
            log.warn("Failed to restore from Redis for session {}", sessionId, e);
        }

        // Fallback: load from PostgreSQL
        try {
            ResearchCheckpoint checkpoint = checkpointMapper.selectOne(
                new LambdaQueryWrapper<ResearchCheckpoint>()
                    .eq(ResearchCheckpoint::getSessionId, sessionId)
                    .orderByDesc(ResearchCheckpoint::getCreatedAt)
                    .last("LIMIT 1")
            );
            if (checkpoint != null) {
                return objectMapper.readValue(checkpoint.getStateJson(), ResearchState.class);
            }
        } catch (Exception e) {
            log.error("Failed to restore from DB for session {}", sessionId, e);
        }

        return null;
    }

    public void markCancelled(String sessionId) {
        redisTemplate.opsForValue().set(STATUS_PREFIX + sessionId + STATUS_SUFFIX, "cancelled", REDIS_TTL_HOURS, TimeUnit.HOURS);
        log.info("Session {} marked as cancelled", sessionId);
    }

    public boolean isCancelled(String sessionId) {
        String status = redisTemplate.opsForValue().get(STATUS_PREFIX + sessionId + STATUS_SUFFIX);
        return "cancelled".equals(status);
    }

    public void markCompleted(String sessionId) {
        redisTemplate.opsForValue().set(STATUS_PREFIX + sessionId + STATUS_SUFFIX, "completed", REDIS_TTL_HOURS, TimeUnit.HOURS);
    }
}
