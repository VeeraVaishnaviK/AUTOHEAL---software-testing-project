package com.autoheal.service;

import com.autoheal.model.HealingRecord;
import com.autoheal.model.TestCaseResult;
import com.autoheal.model.TestOutcome;
import com.autoheal.model.TestRunSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Generates JSON run summaries and standalone HTML reports under data/reports/.
 */
@Service
public class ReportGenerator {

    private static final Logger log = LoggerFactory.getLogger(ReportGenerator.class);

    private final HistoryService historyService;

    public ReportGenerator(HistoryService historyService) {
        this.historyService = historyService;
    }

    public TestRunSummary generate(TestRunSummary summary, List<HealingRecord> healingRecords) {
        Path reportsDir = historyService.getDataDir().resolve("reports");
        String htmlFileName = summary.runId() + ".html";
        Path jsonPath = reportsDir.resolve(summary.runId() + ".json");
        Path htmlPath = reportsDir.resolve(htmlFileName);

        TestRunSummary finalSummary = new TestRunSummary(
                summary.runId(), summary.suiteName(), summary.appVersion(), summary.browser(),
                summary.headless(), summary.healingEnabled(), summary.startedAt(), summary.finishedAt(),
                summary.durationMs(), summary.status(), summary.totalTests(), summary.passed(),
                summary.healedPassed(), summary.failed(), summary.skipped(), summary.results(),
                htmlFileName
        );

        HistoryService.writeJsonAtomically(jsonPath, finalSummary);
        historyService.saveTestRun(finalSummary);

        try {
            Files.createDirectories(reportsDir);
            Files.writeString(htmlPath, buildHtml(finalSummary, healingRecords), StandardCharsets.UTF_8);
            log.info("Generated HTML report: {}", htmlPath);
        } catch (IOException e) {
            log.error("Failed to write HTML report {}: {}", htmlPath, e.getMessage());
        }
        return finalSummary;
    }

    private String buildHtml(TestRunSummary s, List<HealingRecord> healings) {
        StringBuilder testRows = new StringBuilder();
        for (TestCaseResult r : s.results()) {
            String badgeClass = switch (r.outcome()) {
                case PASSED -> "badge-pass";
                case HEALED_PASSED -> "badge-healed";
                case FAILED -> "badge-fail";
                case SKIPPED -> "badge-skip";
            };
            String ssHtml = (r.screenshotPath() != null && !r.screenshotPath().isBlank())
                    ? "<a href=\"../screenshots/" + esc(r.screenshotPath()) + "\" target=\"_blank\">View</a>"
                    : "-";
            testRows.append("<tr>")
                    .append("<td>").append(esc(r.testName())).append("</td>")
                    .append("<td><span class=\"badge ").append(badgeClass).append("\">").append(r.outcome()).append("</span></td>")
                    .append("<td>").append(r.durationMs()).append(" ms</td>")
                    .append("<td>").append(r.healingRecordIds() == null ? 0 : r.healingRecordIds().size()).append("</td>")
                    .append("<td>").append(ssHtml).append("</td>")
                    .append("<td class=\"err\">").append(esc(r.errorMessage() == null ? "" : r.errorMessage())).append("</td>")
                    .append("</tr>");
        }

        StringBuilder healingRows = new StringBuilder();
        if (healings.isEmpty()) {
            healingRows.append("<tr><td colspan=\"7\" style=\"text-align:center;color:#64748b;\">No healing events recorded for this run.</td></tr>");
        } else {
            for (HealingRecord h : healings) {
                String ssLink = (h.screenshotPath() != null && !h.screenshotPath().isBlank())
                        ? "<a href=\"../screenshots/" + esc(h.screenshotPath()) + "\" target=\"_blank\">Screenshot</a>"
                        : "-";
                healingRows.append("<tr>")
                        .append("<td>").append(esc(h.testName())).append("</td>")
                        .append("<td>").append(esc(h.step())).append("</td>")
                        .append("<td><code>").append(esc(h.originalStrategy() + "=" + h.originalLocator())).append("</code></td>")
                        .append("<td><code>").append(esc(h.replacementStrategy() + "=" + h.replacementLocator())).append("</code></td>")
                        .append("<td><strong>").append(String.format("%.2f", h.score())).append("</strong></td>")
                        .append("<td>").append(h.decision()).append(" / ").append(esc(h.retryOutcome())).append("</td>")
                        .append("<td>").append(ssLink).append("</td>")
                        .append("</tr>");
            }
        }

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <title>AutoHeal Report - %s</title>
                  <style>
                    body { font-family: system-ui, -apple-system, sans-serif; margin: 0; background: #f8fafc; color: #0f172a; }
                    header { background: #0f172a; color: #fff; padding: 20px 32px; }
                    header h1 { margin: 0; font-size: 20px; }
                    header p { margin: 4px 0 0; color: #94a3b8; font-size: 13px; }
                    main { max-width: 1120px; margin: 24px auto; padding: 0 24px; }
                    .stats { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-bottom: 24px; }
                    .stat { background: #fff; border: 1px solid #e2e8f0; border-radius: 8px; padding: 14px; }
                    .stat .label { font-size: 12px; color: #64748b; }
                    .stat .val { font-size: 22px; font-weight: 700; margin-top: 4px; }
                    .card { background: #fff; border: 1px solid #e2e8f0; border-radius: 8px; padding: 20px; margin-bottom: 24px; }
                    table { width: 100%%; border-collapse: collapse; font-size: 13px; }
                    th, td { text-align: left; padding: 10px 8px; border-bottom: 1px solid #e2e8f0; vertical-align: top; }
                    th { color: #475569; font-weight: 600; background: #f8fafc; }
                    .badge { padding: 3px 8px; border-radius: 999px; font-size: 11px; font-weight: 700; }
                    .badge-pass { background: #dcfce7; color: #166534; }
                    .badge-healed { background: #fef3c7; color: #92400e; }
                    .badge-fail { background: #fee2e2; color: #991b1b; }
                    .badge-skip { background: #e2e8f0; color: #475569; }
                    .err { color: #b91c1c; max-width: 320px; word-break: break-word; }
                    code { background: #f1f5f9; padding: 2px 5px; border-radius: 4px; font-size: 12px; }
                  </style>
                </head>
                <body>
                  <header>
                    <h1>AutoHeal Execution Report — %s</h1>
                    <p>Suite: %s | App: %s | Browser: %s | Healing: %s | Duration: %d ms</p>
                  </header>
                  <main>
                    <section class="stats">
                      <div class="stat"><div class="label">Total</div><div class="val">%d</div></div>
                      <div class="stat"><div class="label">Passed</div><div class="val" style="color:#16a34a;">%d</div></div>
                      <div class="stat"><div class="label">Healed Passed</div><div class="val" style="color:#d97706;">%d</div></div>
                      <div class="stat"><div class="label">Failed</div><div class="val" style="color:#dc2626;">%d</div></div>
                      <div class="stat"><div class="label">Skipped</div><div class="val" style="color:#64748b;">%d</div></div>
                      <div class="stat"><div class="label">Status</div><div class="val" style="font-size:16px;">%s</div></div>
                    </section>
                    <section class="card">
                      <h2>Test Results</h2>
                      <table>
                        <thead><tr><th>Test</th><th>Outcome</th><th>Duration</th><th>Healings</th><th>Screenshot</th><th>Error</th></tr></thead>
                        <tbody>%s</tbody>
                      </table>
                    </section>
                    <section class="card">
                      <h2>Self-Healing Audit</h2>
                      <table>
                        <thead><tr><th>Test</th><th>Step</th><th>Original</th><th>Replacement</th><th>Score</th><th>Decision / Retry</th><th>Screenshot</th></tr></thead>
                        <tbody>%s</tbody>
                      </table>
                    </section>
                  </main>
                </body>
                </html>
                """.formatted(
                esc(s.runId()), esc(s.runId()),
                esc(s.suiteName()), esc(s.appVersion()), esc(s.browser()),
                s.healingEnabled() ? "ON" : "OFF", s.durationMs(),
                s.totalTests(), s.passed(), s.healedPassed(), s.failed(), s.skipped(), esc(s.status()),
                testRows, healingRows
        );
    }

    private String esc(String v) {
        if (v == null) return "";
        return v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
