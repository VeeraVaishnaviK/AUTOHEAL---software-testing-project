package com.autoheal.controller;

import com.autoheal.model.HealingDecision;
import com.autoheal.model.HealingRecord;
import com.autoheal.model.TestRunSummary;
import com.autoheal.service.HistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final HistoryService historyService;

    public DashboardController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public Map<String, Object> getDashboard() {
        List<TestRunSummary> runs = historyService.getAllTestRuns();
        List<HealingRecord> healings = historyService.getAllHealingRecords();

        int totalRuns = runs.size();
        int totalTests = runs.stream().mapToInt(TestRunSummary::totalTests).sum();
        int passed = runs.stream().mapToInt(TestRunSummary::passed).sum();
        int healedPassed = runs.stream().mapToInt(TestRunSummary::healedPassed).sum();
        int failed = runs.stream().mapToInt(TestRunSummary::failed).sum();
        int skipped = runs.stream().mapToInt(TestRunSummary::skipped).sum();

        double successRate = totalTests == 0 ? 0.0 : Math.round(((passed + healedPassed) * 10000.0) / totalTests) / 100.0;
        double avgDurationMs = totalRuns == 0 ? 0.0 : Math.round(runs.stream().mapToLong(TestRunSummary::durationMs).average().orElse(0.0));

        long autoHealedCount = healings.stream().filter(h -> h.decision() == HealingDecision.AUTO_HEAL).count();
        long pendingCount = healings.stream().filter(h -> "PENDING".equals(h.approvalStatus())).count();
        long rejectedCount = healings.stream().filter(h -> h.decision() == HealingDecision.REJECTED).count();

        List<TestRunSummary> chronological = new java.util.ArrayList<>(runs.stream().limit(12).toList());
        Collections.reverse(chronological);

        List<Map<String, Object>> trendSeries = chronological.stream().map(r -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("runId", r.runId());
            point.put("label", r.runId().replace("run-", "#"));
            point.put("passed", r.passed());
            point.put("healed", r.healedPassed());
            point.put("failed", r.failed());
            point.put("skipped", r.skipped());
            point.put("durationMs", r.durationMs());
            point.put("appVersion", r.appVersion());
            return point;
        }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRuns", totalRuns);
        result.put("totalTests", totalTests);
        result.put("passed", passed);
        result.put("healedPassed", healedPassed);
        result.put("failed", failed);
        result.put("skipped", skipped);
        result.put("successRate", successRate);
        result.put("avgDurationMs", avgDurationMs);
        result.put("totalHealingAttempts", healings.size());
        result.put("autoHealedCount", autoHealedCount);
        result.put("pendingApprovals", pendingCount);
        result.put("rejectedHealings", rejectedCount);
        result.put("trendSeries", trendSeries);
        result.put("recentRuns", runs.stream().limit(5).toList());
        return result;
    }
}
