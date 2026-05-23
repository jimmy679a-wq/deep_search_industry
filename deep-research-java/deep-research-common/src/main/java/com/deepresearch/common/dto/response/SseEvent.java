package com.deepresearch.common.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SseEvent {
    private String event;
    private Object data;
    private String sessionId;
    private long timestamp = System.currentTimeMillis();

    public SseEvent(String event, Object data, String sessionId) {
        this.event = event;
        this.data = data;
        this.sessionId = sessionId;
        this.timestamp = System.currentTimeMillis();
    }
}
