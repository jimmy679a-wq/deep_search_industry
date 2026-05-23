package com.deepresearch.backend.workflow;

import com.deepresearch.common.dto.response.SseEvent;
import com.deepresearch.common.model.ResearchState;
import reactor.core.publisher.Sinks;

@FunctionalInterface
public interface WorkflowNode {
    void execute(ResearchState state, Sinks.Many<SseEvent> sink);
}
