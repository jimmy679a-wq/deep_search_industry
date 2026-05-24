package com.deepresearch.common.dto.request;

import lombok.Data;

@Data
public class ResearchStartRequest {
    private String query;
    private boolean searchWeb = true;
    private boolean searchLocal = false;
    private Long selectedKbId;
}
