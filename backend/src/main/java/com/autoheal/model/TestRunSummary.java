package com.autoheal.model;

import java.util.List;

public record TestRunSummary(
        String runId,
        String suiteName,
        String appVersion,
        String browser,
        boolean headless,
        boolean healingEnabled,
        String startedAt,
        String finishedAt,
        long durationMs,
        String status,
        int totalTests,
        int passed,
        int healedPassed,
        int failed,
        int skipped,
        List<TestCaseResult> results,
        String htmlReportPath
) {
}
