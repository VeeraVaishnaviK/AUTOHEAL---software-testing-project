package com.autoheal.engine;

import com.autoheal.model.AutoHealSettings;
import com.autoheal.model.CandidateScore;
import com.autoheal.model.ElementProfile;
import com.autoheal.model.GateCheckResult;
import com.autoheal.model.HealingDecision;
import com.autoheal.model.HealingRecord;
import com.autoheal.service.HistoryService;
import com.autoheal.service.SettingsService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * Orchestrates deterministic self-healing:
 * DOM analysis -> similarity scoring -> ambiguity check -> validation gates ->
 * decision -> locator generation -> single controlled retry -> audit persistence.
 */
public class AutoHealEngine implements SmartDriver.HealingSupport {

    private static final Logger log = LoggerFactory.getLogger(AutoHealEngine.class);

    public interface HealingEventSink {
        void onEvent(String type, String message, Object payload);
    }

    private final DOMAnalyzer domAnalyzer;
    private final SimilarityCalculator similarityCalculator;
    private final LocatorGenerator locatorGenerator;
    private final HealingValidator validator;
    private final RetryHandler retryHandler;
    private final SettingsService settingsService;
    private final HistoryService historyService;
    private final ElementProfiler profiler;

    private String currentRunId = "";
    private String currentTestName = "";
    private HealingEventSink eventSink;
    private final List<String> currentTestHealingIds = new ArrayList<>();

    public AutoHealEngine() {
        this(new DOMAnalyzer(), new SimilarityCalculator(), new LocatorGenerator(),
                new HealingValidator(), new RetryHandler(), new SettingsService(),
                new HistoryService(), new ElementProfiler());
    }

    public AutoHealEngine(DOMAnalyzer domAnalyzer, SimilarityCalculator similarityCalculator,
                          LocatorGenerator locatorGenerator, HealingValidator validator,
                          RetryHandler retryHandler, SettingsService settingsService,
                          HistoryService historyService, ElementProfiler profiler) {
        this.domAnalyzer = domAnalyzer;
        this.similarityCalculator = similarityCalculator;
        this.locatorGenerator = locatorGenerator;
        this.validator = validator;
        this.retryHandler = retryHandler;
        this.settingsService = settingsService;
        this.historyService = historyService;
        this.profiler = profiler;
    }

    public void setExecutionContext(String runId, String testName, HealingEventSink sink) {
        this.currentRunId = runId == null ? "" : runId;
        this.currentTestName = testName == null ? "" : testName;
        this.eventSink = sink;
        this.currentTestHealingIds.clear();
    }

    public List<String> getCurrentTestHealingIds() {
        return List.copyOf(currentTestHealingIds);
    }

    @Override
    public By attemptHeal(WebDriver driver, ElementProfile failedProfile,
                          DiagnosticsCollector.DiagnosticsArtifact diagnostics,
                          String failureReason, Function<By, Void> retryAction) {
        AutoHealSettings settings = settingsService.getSettings();
        if (!settings.healingEnabled()) {
            return null;
        }

        emit("HEALING_TRIGGERED", "Healing triggered for " + failedProfile.logicalName(), failedProfile);

        String html = diagnostics != null && diagnostics.pageSource() != null && !diagnostics.pageSource().isBlank()
                ? diagnostics.pageSource()
                : (driver != null ? driver.getPageSource() : "");

        HealingOutcome outcome = evaluateCandidates(driver, html, failedProfile, settings);

        String recordId = "heal-" + UUID.randomUUID().toString().substring(0, 8);
        String retryStatus = "NOT_ATTEMPTED";
        By healedBy = null;

        if (outcome.decision == HealingDecision.AUTO_HEAL && outcome.bestLocator != null) {
            RetryHandler.RetryOutcome retry = retryHandler.retryOnce(outcome.bestLocator.seleniumBy(), settings, retryAction);
            retryStatus = retry.status();
            emit("RETRY_RESULT", retry.detail(), retry);
            if (retry.succeeded()) {
                healedBy = outcome.bestLocator.seleniumBy();
                if (driver != null) {
                    try {
                        profiler.captureAndCache(
                                driver,
                                driver.findElement(healedBy),
                                failedProfile.logicalName(),
                                healedBy,
                                failedProfile.intendedAction()
                        );
                    } catch (Exception ignored) {
                        // Best-effort profile refresh
                    }
                }
            }
        }

        String approvalStatus = outcome.decision == HealingDecision.PENDING_MANUAL_APPROVAL
                ? "PENDING"
                : (outcome.decision == HealingDecision.AUTO_HEAL ? "AUTO_APPROVED" : "REJECTED");

        HealingRecord record = new HealingRecord(
                recordId,
                Instant.now().toString(),
                currentRunId,
                currentTestName,
                failedProfile.logicalName(),
                failedProfile.locatorStrategy(),
                failedProfile.locatorValue(),
                outcome.bestLocator != null ? outcome.bestLocator.strategy() : "",
                outcome.bestLocator != null ? outcome.bestLocator.value() : "",
                outcome.topScore,
                outcome.topBreakdown,
                outcome.candidateSummaries,
                outcome.gateResults,
                outcome.decision,
                retryStatus,
                approvalStatus,
                diagnostics != null ? diagnostics.screenshotFileName() : "",
                diagnostics != null ? diagnostics.domSnapshotFileName() : "",
                outcome.reason
        );

        historyService.saveHealingRecord(record);
        currentTestHealingIds.add(recordId);
        var ctx = com.autoheal.runner.ExecutionContextHolder.get();
        if (ctx != null) {
            ctx.currentTestHealingIds().add(recordId);
        }
        emit("HEALING_DECISION", outcome.decision + " (" + outcome.topScore + "): " + outcome.reason, record);

        return healedBy;
    }

    /**
     * Pure deterministic evaluation pipeline — also directly unit-testable with static HTML fixtures.
     */
    public HealingOutcome evaluateCandidates(WebDriver driver, String html, ElementProfile failedProfile,
                                             AutoHealSettings settings) {
        Document doc = Jsoup.parse(html == null ? "" : html);
        List<DOMAnalyzer.DomCandidate> domCandidates = domAnalyzer.extractCandidates(html, failedProfile);

        if (domCandidates.isEmpty()) {
            return new HealingOutcome(HealingDecision.REJECTED, 0.0, List.of(), List.of(), List.of(),
                    null, "No compatible candidates found in DOM");
        }

        record ScoredDomCandidate(DOMAnalyzer.DomCandidate dom, CandidateScore score, LocatorGenerator.GeneratedLocator loc) {}

        List<ScoredDomCandidate> scored = new ArrayList<>();
        for (DOMAnalyzer.DomCandidate dc : domCandidates) {
            SimilarityCalculator.ScoreResult sr = similarityCalculator.calculate(failedProfile, dc.profile(), settings);
            LocatorGenerator.GeneratedLocator loc = locatorGenerator.generate(dc.jsoupElement(), dc.jsoupElement().ownerDocument());
            CandidateScore cs = new CandidateScore(dc.profile(), sr.totalScore(), sr.breakdown(), loc.strategy(), loc.value());
            scored.add(new ScoredDomCandidate(dc, cs, loc));
            emit("CANDIDATE_SCORED", loc.strategy() + "=" + loc.value() + " score=" + sr.totalScore(), cs);
        }

        scored.sort(Comparator.comparingDouble((ScoredDomCandidate s) -> s.score().totalScore()).reversed());

        List<HealingRecord.CandidateSummary> summaries = scored.stream()
                .limit(5)
                .map(s -> new HealingRecord.CandidateSummary(
                        s.dom().profile().tag(),
                        s.dom().profile().id(),
                        s.dom().profile().name(),
                        s.dom().profile().visibleText(),
                        s.loc().strategy(),
                        s.loc().value(),
                        s.score().totalScore()
                ))
                .toList();

        ScoredDomCandidate top = scored.get(0);
        double topScore = top.score().totalScore();

        // Ambiguity check: if top 2 candidates are within ambiguityMargin
        if (scored.size() >= 2) {
            double secondScore = scored.get(1).score().totalScore();
            if (topScore >= settings.manualApprovalThreshold()
                    && (topScore - secondScore) <= settings.ambiguityMargin()) {
                return new HealingOutcome(
                        HealingDecision.REJECTED,
                        topScore,
                        top.score().breakdown(),
                        summaries,
                        List.of(new GateCheckResult("AMBIGUITY_CHECK", false,
                                String.format("Ambiguous top candidates: %.2f vs %.2f (margin=%d)",
                                        topScore, secondScore, settings.ambiguityMargin()))),
                        top.loc(),
                        String.format("AMBIGUOUS: top two candidates within %d points (%.2f vs %.2f)",
                                settings.ambiguityMargin(), topScore, secondScore)
                );
            }
        }

        if (topScore < settings.manualApprovalThreshold()) {
            return new HealingOutcome(
                    HealingDecision.REJECTED,
                    topScore,
                    top.score().breakdown(),
                    summaries,
                    List.of(),
                    top.loc(),
                    String.format("Score %.2f below minimum threshold %d", topScore, settings.manualApprovalThreshold())
            );
        }

        // Run all safety gates
        HealingValidator.ValidationResult validation = validator.validate(
                driver, top.loc().seleniumBy(), failedProfile, top.dom().profile()
        );
        if (!validation.allPassed()) {
            String failedGates = validation.gates().stream()
                    .filter(g -> !g.passed())
                    .map(g -> g.gateName() + ": " + g.detail())
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("Validation gate failed");
            return new HealingOutcome(
                    HealingDecision.REJECTED,
                    topScore,
                    top.score().breakdown(),
                    summaries,
                    validation.gates(),
                    top.loc(),
                    "Validation gates failed: " + failedGates
            );
        }

        if (topScore >= settings.autoHealThreshold()) {
            return new HealingOutcome(
                    HealingDecision.AUTO_HEAL,
                    topScore,
                    top.score().breakdown(),
                    summaries,
                    validation.gates(),
                    top.loc(),
                    String.format("Auto-healed with score %.2f >= %d and all safety gates passed",
                            topScore, settings.autoHealThreshold())
            );
        }

        // 70 - 84 band
        if (settings.manualApprovalEnabled()) {
            return new HealingOutcome(
                    HealingDecision.PENDING_MANUAL_APPROVAL,
                    topScore,
                    top.score().breakdown(),
                    summaries,
                    validation.gates(),
                    top.loc(),
                    String.format("Score %.2f in manual approval band (%d-%d); awaiting approval",
                            topScore, settings.manualApprovalThreshold(), settings.autoHealThreshold() - 1)
            );
        }

        return new HealingOutcome(
                HealingDecision.REJECTED,
                topScore,
                top.score().breakdown(),
                summaries,
                validation.gates(),
                top.loc(),
                String.format("Score %.2f below auto-heal threshold %d (manual approval disabled)",
                        topScore, settings.autoHealThreshold())
        );
    }

    private void emit(String type, String message, Object payload) {
        if (eventSink != null) {
            try {
                eventSink.onEvent(type, message, payload);
            } catch (Exception e) {
                log.debug("Event sink error: {}", e.getMessage());
            }
        }
    }

    public record HealingOutcome(
            HealingDecision decision,
            double topScore,
            List<com.autoheal.model.AttributeScoreBreakdown> topBreakdown,
            List<HealingRecord.CandidateSummary> candidateSummaries,
            List<GateCheckResult> gateResults,
            LocatorGenerator.GeneratedLocator bestLocator,
            String reason
    ) {
    }
}
