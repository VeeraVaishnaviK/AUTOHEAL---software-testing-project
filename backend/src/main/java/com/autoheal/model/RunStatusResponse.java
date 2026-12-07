package com.autoheal.model;

public record RunStatusResponse(
        String runId,
        String suite,
        String appVersion,
        String browser,
        boolean healingEnabled,
        boolean headless,
        String status,
        String startedAt,
        String finishedAt,
        int totalTests,
        int completedTests,
        boolean stopRequested,
        TestRunSummary summary
) {
}
