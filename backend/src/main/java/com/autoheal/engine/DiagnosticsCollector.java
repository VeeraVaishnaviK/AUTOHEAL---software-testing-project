package com.autoheal.engine;

import com.autoheal.config.AutoHealProperties;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

/**
 * Captures failure/healing screenshots and DOM snapshots into data/.
 */
public class DiagnosticsCollector {

    private static final Logger log = LoggerFactory.getLogger(DiagnosticsCollector.class);

    public record DiagnosticsArtifact(String screenshotFileName, String domSnapshotFileName, String pageSource) {
    }

    private final Path dataDir;

    public DiagnosticsCollector() {
        this(AutoHealProperties.resolveDirectory("", "data"));
    }

    public DiagnosticsCollector(Path dataDir) {
        this.dataDir = dataDir;
    }

    public DiagnosticsArtifact capture(WebDriver driver, String label) {
        String safeLabel = (label == null ? "step" : label).replaceAll("[^a-zA-Z0-9._-]", "_");
        long ts = Instant.now().toEpochMilli();
        String screenshotName = safeLabel + "_" + ts + ".png";
        String domName = safeLabel + "_" + ts + ".html";

        String pageSource = "";
        try {
            pageSource = driver.getPageSource();
            Path domDir = dataDir.resolve("dom-snapshots");
            Files.createDirectories(domDir);
            Files.writeString(domDir.resolve(domName), pageSource, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Failed to capture DOM snapshot for {}: {}", safeLabel, e.getMessage());
            domName = "";
        }

        try {
            if (driver instanceof TakesScreenshot tsDriver) {
                Path ssDir = dataDir.resolve("screenshots");
                Files.createDirectories(ssDir);
                byte[] png = tsDriver.getScreenshotAs(OutputType.BYTES);
                Files.write(ssDir.resolve(screenshotName), png);
            } else {
                screenshotName = "";
            }
        } catch (Exception e) {
            log.warn("Failed to capture screenshot for {}: {}", safeLabel, e.getMessage());
            screenshotName = "";
        }

        return new DiagnosticsArtifact(screenshotName, domName, pageSource);
    }
}
