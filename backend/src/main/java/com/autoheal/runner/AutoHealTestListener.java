package com.autoheal.runner;

import com.autoheal.model.HealingDecision;
import com.autoheal.model.HealingRecord;
import com.autoheal.model.TestCaseResult;
import com.autoheal.model.TestOutcome;
import com.autoheal.model.TestRunSummary;
import com.autoheal.service.HistoryService;
import com.autoheal.service.ReportGenerator;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * TestNG listener recording lifecycle events, PASSED / HEALED_PASSED / FAILED / SKIPPED outcomes,
 * durations, and generating JSON + HTML reports.
 */
public class AutoHealTestListener implements ITestListener, ISuiteListener {

    private final HistoryService historyService = new HistoryService();
    private final ReportGenerator reportGenerator = new ReportGenerator(historyService);

    private final List<TestCaseResult> results = new ArrayList<>();
    private final List<String> allHealingIds = new ArrayList<>();
    private long suiteStartMs;
    private String startedAt;
    private String runId;

    @Override
    public void onStart(ISuite suite) {
        this.suiteStartMs = System.currentTimeMillis();
        this.startedAt = Instant.now().toString();
        ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();
        this.runId = (ctx != null && ctx.runId() != null && !ctx.runId().isBlank())
                ? ctx.runId()
                : "run-" + UUID.randomUUID().toString().substring(0, 8);
        results.clear();
        allHealingIds.clear();
        if (ctx != null) {
            ctx.emit("RUN_STARTED", "Suite started: " + suite.getName(), this.runId);
        }
    }

    @Override
    public void onTestStart(ITestResult result) {
        ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();
        if (ctx != null) {
            ctx.currentTestHealingIds().clear();
            ctx.currentTestScreenshots().clear();
            ctx.emit("TEST_STARTED", "Started " + fullTestName(result), fullTestName(result));
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        recordResult(result, true, false);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        recordResult(result, false, false);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        recordResult(result, false, true);
    }

    @Override
    public void onFinish(ISuite suite) {
        long duration = System.currentTimeMillis() - suiteStartMs;
        String finishedAt = Instant.now().toString();
        ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();

        int passed = (int) results.stream().filter(r -> r.outcome() == TestOutcome.PASSED).count();
        int healedPassed = (int) results.stream().filter(r -> r.outcome() == TestOutcome.HEALED_PASSED).count();
        int failed = (int) results.stream().filter(r -> r.outcome() == TestOutcome.FAILED).count();
        int skipped = (int) results.stream().filter(r -> r.outcome() == TestOutcome.SKIPPED).count();

        String status = (ctx != null && ctx.stopRequested().get())
                ? "STOPPED"
                : (failed > 0 ? "COMPLETED_WITH_FAILURES" : "COMPLETED");

        String suiteName = ctx != null ? ctx.suiteName() : suite.getName();
        String appVersion = ctx != null ? ctx.appVersion() : System.getProperty("app.version", "original");
        String browser = ctx != null ? ctx.browser() : System.getProperty("browser", "chrome");
        boolean headless = ctx != null ? ctx.headless() : Boolean.parseBoolean(System.getProperty("headless", "true"));
        boolean healingEnabled = ctx != null ? ctx.healingEnabled() : Boolean.parseBoolean(System.getProperty("healing.enabled", "false"));

        List<HealingRecord> runHealings = allHealingIds.stream()
                .map(id -> historyService.getHealingRecord(id).orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();

        TestRunSummary summary = new TestRunSummary(
                runId, suiteName, appVersion, browser, headless, healingEnabled,
                startedAt, finishedAt, duration, status,
                results.size(), passed, healedPassed, failed, skipped,
                List.copyOf(results), ""
        );
        TestRunSummary generated = reportGenerator.generate(summary, runHealings);
        if (ctx != null) {
            ctx.emit("RUN_FINISHED", "Run finished: " + status, generated);
        }
    }

    private void recordResult(ITestResult result, boolean success, boolean skipped) {
        long duration = result.getEndMillis() - result.getStartMillis();
        ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();
        List<String> healingIds = ctx != null ? List.copyOf(ctx.currentTestHealingIds()) : List.of();
        allHealingIds.addAll(healingIds);

        TestOutcome outcome;
        if (skipped) {
            outcome = TestOutcome.SKIPPED;
        } else if (!success) {
            outcome = TestOutcome.FAILED;
        } else {
            boolean anyHealedPassed = healingIds.stream()
                    .map(id -> historyService.getHealingRecord(id).orElse(null))
                    .anyMatch(h -> h != null && h.decision() == HealingDecision.AUTO_HEAL && "RETRY_PASSED".equals(h.retryOutcome()));
            outcome = anyHealedPassed ? TestOutcome.HEALED_PASSED : TestOutcome.PASSED;
        }

        String error = result.getThrowable() != null ? result.getThrowable().getMessage() : "";
        String screenshot = (ctx != null && !ctx.currentTestScreenshots().isEmpty())
                ? ctx.currentTestScreenshots().get(ctx.currentTestScreenshots().size() - 1)
                : "";

        TestCaseResult tcr = new TestCaseResult(
                fullTestName(result),
                result.getTestClass().getRealClass().getSimpleName(),
                result.getMethod().getMethodName(),
                outcome,
                Math.max(0, duration),
                error,
                screenshot,
                healingIds
        );
        synchronized (results) {
            results.add(tcr);
        }
        if (ctx != null) {
            ctx.emit("TEST_FINISHED", fullTestName(result) + " -> " + outcome, tcr);
        }
    }

    private String fullTestName(ITestResult result) {
        return result.getTestClass().getRealClass().getSimpleName() + "." + result.getMethod().getMethodName();
    }
}
