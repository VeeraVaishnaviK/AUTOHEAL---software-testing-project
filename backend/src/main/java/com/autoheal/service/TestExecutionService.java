package com.autoheal.service;

import com.autoheal.engine.AutoHealEngine;
import com.autoheal.model.AutoHealSettings;
import com.autoheal.model.RunRequest;
import com.autoheal.model.RunStatusResponse;
import com.autoheal.model.TestRunSummary;
import com.autoheal.runner.ExecutionContextHolder;
import com.autoheal.runner.TestNGRunner;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class TestExecutionService {

    private static final Logger log = LoggerFactory.getLogger(TestExecutionService.class);

    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "autoheal-worker");
        t.setDaemon(true);
        return t;
    });

    private final SettingsService settingsService;
    private final HistoryService historyService;
    private final EventStreamService eventStreamService;
    private final TestNGRunner testNGRunner = new TestNGRunner();

    private final Map<String, ActiveRun> runs = new ConcurrentHashMap<>();

    public TestExecutionService(SettingsService settingsService,
                                HistoryService historyService,
                                EventStreamService eventStreamService) {
        this.settingsService = settingsService;
        this.historyService = historyService;
        this.eventStreamService = eventStreamService;
    }

    public RunStatusResponse startRun(RunRequest request) {
        AutoHealSettings settings = settingsService.getSettings();
        String suite = request != null && request.suite() != null && !request.suite().isBlank()
                ? request.suite() : "all";
        String appVersion = request != null && request.appVersion() != null && !request.appVersion().isBlank()
                ? request.appVersion() : "modified";
        String browser = request != null && request.browser() != null && !request.browser().isBlank()
                ? request.browser() : settings.browser();
        boolean healing = request != null && request.healingEnabled() != null
                ? request.healingEnabled() : settings.healingEnabled();
        boolean headless = request != null && request.headless() != null
                ? request.headless() : settings.headless();

        String runId = "run-" + UUID.randomUUID().toString().substring(0, 8);
        String startedAt = Instant.now().toString();
        int estimatedTotal = TestNGRunner.estimateTestCount(suite);

        ActiveRun active = new ActiveRun(
                runId, suite, appVersion, browser, healing, headless,
                "QUEUED", startedAt, estimatedTotal
        );
        runs.put(runId, active);

        AutoHealEngine.HealingEventSink sink = (type, message, payload) -> {
            if ("TEST_FINISHED".equals(type)) {
                active.completedTests.incrementAndGet();
            }
            eventStreamService.publish(runId, type, message, payload);
        };

        ExecutionContextHolder.Context ctx = new ExecutionContextHolder.Context(
                runId, suite, appVersion, browser, headless, healing,
                sink, active.stopRequested,
                new CopyOnWriteArrayList<>(), new CopyOnWriteArrayList<>()
        );

        executor.submit(() -> {
            active.status = "RUNNING";
            try {
                testNGRunner.runSuite(ctx);
                Optional<TestRunSummary> saved = historyService.getTestRun(runId);
                active.summary = saved.orElse(null);
                active.status = active.stopRequested.get()
                        ? "STOPPED"
                        : (active.summary != null ? active.summary.status() : "COMPLETED");
            } catch (Exception e) {
                log.error("Test execution {} failed: {}", runId, e.getMessage(), e);
                active.status = "ERROR";
                eventStreamService.publish(runId, "RUN_ERROR", e.getMessage(), null);
            } finally {
                active.finishedAt = Instant.now().toString();
            }
        });

        return active.toResponse();
    }

    public Optional<RunStatusResponse> getStatus(String runId) {
        ActiveRun active = runs.get(runId);
        if (active != null) {
            return Optional.of(active.toResponse());
        }
        return historyService.getTestRun(runId).map(s -> new RunStatusResponse(
                s.runId(), s.suiteName(), s.appVersion(), s.browser(),
                s.healingEnabled(), s.headless(), s.status(), s.startedAt(), s.finishedAt(),
                s.totalTests(), s.results().size(), false, s
        ));
    }

    public boolean stopRun(String runId) {
        ActiveRun active = runs.get(runId);
        if (active == null) {
            return false;
        }
        active.stopRequested.set(true);
        eventStreamService.publish(runId, "STOP_REQUESTED", "Cooperative stop requested for " + runId, null);
        return true;
    }

    public List<Map<String, Object>> listSuites() {
        return List.of(
                Map.of(
                        "id", "all",
                        "name", "Full ShopPortal Suite",
                        "tags", List.of("smoke", "regression"),
                        "tests", List.of("LoginTests.validLoginTest", "LoginTests.invalidLoginTest",
                                "RegistrationTests.registrationTest", "SearchTests.searchAndAddToCartTest",
                                "CheckoutTests.checkoutTest")
                ),
                Map.of(
                        "id", "smoke",
                        "name", "Smoke Suite",
                        "tags", List.of("smoke"),
                        "tests", List.of("LoginTests.validLoginTest", "SearchTests.searchAndAddToCartTest", "CheckoutTests.checkoutTest")
                ),
                Map.of(
                        "id", "login",
                        "name", "Authentication Suite",
                        "tags", List.of("smoke", "login"),
                        "tests", List.of("LoginTests.validLoginTest", "LoginTests.invalidLoginTest")
                ),
                Map.of(
                        "id", "registration",
                        "name", "Registration Suite",
                        "tags", List.of("regression", "registration"),
                        "tests", List.of("RegistrationTests.registrationTest")
                ),
                Map.of(
                        "id", "search",
                        "name", "Catalog Search Suite",
                        "tags", List.of("smoke", "search"),
                        "tests", List.of("SearchTests.searchAndAddToCartTest")
                ),
                Map.of(
                        "id", "checkout",
                        "name", "Checkout Suite",
                        "tags", List.of("smoke", "checkout"),
                        "tests", List.of("CheckoutTests.checkoutTest")
                )
        );
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    private static class ActiveRun {
        final String runId;
        final String suite;
        final String appVersion;
        final String browser;
        final boolean healingEnabled;
        final boolean headless;
        final String startedAt;
        final int totalTests;
        final AtomicInteger completedTests = new AtomicInteger(0);
        final AtomicBoolean stopRequested = new AtomicBoolean(false);
        volatile String status;
        volatile String finishedAt = "";
        volatile TestRunSummary summary;

        ActiveRun(String runId, String suite, String appVersion, String browser,
                  boolean healingEnabled, boolean headless, String status, String startedAt, int totalTests) {
            this.runId = runId;
            this.suite = suite;
            this.appVersion = appVersion;
            this.browser = browser;
            this.healingEnabled = healingEnabled;
            this.headless = headless;
            this.status = status;
            this.startedAt = startedAt;
            this.totalTests = totalTests;
        }

        RunStatusResponse toResponse() {
            return new RunStatusResponse(
                    runId, suite, appVersion, browser, healingEnabled, headless,
                    status, startedAt, finishedAt, totalTests, completedTests.get(),
                    stopRequested.get(), summary
            );
        }
    }
}
