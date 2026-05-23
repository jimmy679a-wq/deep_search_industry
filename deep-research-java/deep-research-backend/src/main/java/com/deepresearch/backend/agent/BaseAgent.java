package com.deepresearch.backend.agent;

import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.model.ResearchState;
import com.deepresearch.common.util.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Sinks;

import java.util.Map;

@Slf4j
public abstract class BaseAgent {

    protected final ChatLanguageModel chatModel;

    protected BaseAgent(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    public abstract String getName();

    public abstract void process(ResearchState state, Sinks.Many<SseEvent> sink);

    protected String callLlm(String prompt) {
        return callLlm(prompt, 3);
    }

    protected String callLlm(String prompt, int maxRetries) {
        for (int i = 0; i < maxRetries; i++) {
            try {
                log.info("[{}] LLM call attempt {}/{}", getName(), i + 1, maxRetries);
                String response = chatModel.chat(prompt);
                if (response != null && !response.isBlank()) {
                    return response.trim();
                }
                log.warn("[{}] LLM returned empty response on attempt {}", getName(), i + 1);
            } catch (Exception e) {
                log.warn("[{}] LLM call failed on attempt {}/{}: {}", getName(), i + 1, maxRetries, e.getMessage());
                if (i == maxRetries - 1) {
                    throw new RuntimeException("LLM call failed after " + maxRetries + " attempts", e);
                }
                try { Thread.sleep(1000L * (i + 1)); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
        throw new RuntimeException("LLM call failed");
    }

    protected JsonNode parseJsonResponse(String response) {
        return JsonParser.parseToJsonNode(response);
    }

    protected <T> T parseJsonResponse(String response, Class<T> clazz) {
        return JsonParser.parse(response, clazz);
    }

    protected void addMessage(ResearchState state, Sinks.Many<SseEvent> sink, String messageType, Object data) {
        SseEvent event = new SseEvent(messageType, data, state.getSessionId());
        // Also add to state.messages for persistence
        state.getMessages().add(Map.of(
            "type", messageType,
            "data", data,
            "timestamp", event.getTimestamp()
        ));
        sink.tryEmitNext(event);
    }

    protected void addThought(ResearchState state, Sinks.Many<SseEvent> sink, String content) {
        addMessage(state, sink, "thought", Map.of("agent", getName(), "content", content));
    }

    protected void addWarning(ResearchState state, Sinks.Many<SseEvent> sink, String content) {
        addMessage(state, sink, "warning", Map.of("agent", getName(), "content", content));
    }

    protected void addError(ResearchState state, Sinks.Many<SseEvent> sink, String content) {
        addMessage(state, sink, "error", Map.of("agent", getName(), "content", content));
        state.getErrors().add(content);
    }
}
