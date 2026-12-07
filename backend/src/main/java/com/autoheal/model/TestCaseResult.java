package com.autoheal.model;

import java.util.List;

public record TestCaseResult(
        String testName,
        String className,
        String methodName,
        TestOutcome outcome,
        long durationMs,
        String errorMessage,
        String screenshotPath,
        List<String> healingRecordIds
) {
}
