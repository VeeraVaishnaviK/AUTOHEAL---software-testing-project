package com.autoheal.model;

import java.util.List;

public record HealingRecord(
        String id,
        String timestamp,
        String runId,
        String testName,
        String step,
        String originalStrategy,
        String originalLocator,
        String replacementStrategy,
        String replacementLocator,
        double score,
        List<AttributeScoreBreakdown> breakdown,
        List<CandidateSummary> candidates,
        List<GateCheckResult> gateResults,
        HealingDecision decision,
        String retryOutcome,
        String approvalStatus,
        String screenshotPath,
        String domSnapshotPath,
        String reason
) {
    public record CandidateSummary(
            String tag,
            String id,
            String name,
            String text,
            String proposedStrategy,
            String proposedLocator,
            double score
    ) {
    }
}
