package com.autoheal.model;

public record ExecutionEvent(
        String timestamp,
        String runId,
        String type,
        String message,
        Object payload
) {
}
