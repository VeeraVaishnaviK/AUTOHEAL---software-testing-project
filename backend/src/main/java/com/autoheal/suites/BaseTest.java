package com.autoheal.suites;

import com.autoheal.config.AutoHealProperties;
import com.autoheal.engine.AutoHealEngine;
import com.autoheal.engine.DOMAnalyzer;
import com.autoheal.engine.DiagnosticsCollector;
import com.autoheal.engine.ElementProfiler;
import com.autoheal.engine.HealingValidator;
import com.autoheal.engine.LocatorGenerator;
import com.autoheal.engine.RetryHandler;
import com.autoheal.engine.SimilarityCalculator;
import com.autoheal.engine.SmartDriver;
import com.autoheal.model.AutoHealSettings;
import com.autoheal.runner.DriverFactory;
import com.autoheal.runner.ExecutionContextHolder;
import com.autoheal.runner.SampleAppServer;
import com.autoheal.service.HistoryService;
import com.autoheal.service.SettingsService;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

public abstract class BaseTest {

    private static final Logger log = LoggerFactory.getLogger(BaseTest.class);
    private static final SampleAppServer SERVER = new SampleAppServer();

    protected WebDriver driver;
    protected SmartDriver smartDriver;
    protected AutoHealEngine autoHealEngine;
    protected String baseUrl;
    protected boolean healingEnabled;

    @BeforeSuite(alwaysRun = true)
    public void startSampleAppServer() throws IOException {
        ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();
        String externalBaseUrl = System.getProperty("sample.app.base-url", "");
        if (ctx == null && externalBaseUrl.isBlank()) {
            SERVER.startIfNeeded();
        } else if (ctx != null && externalBaseUrl.isBlank()) {
            SERVER.startIfNeeded();
        }
    }

    @AfterSuite(alwaysRun = true)
    public void stopSampleAppServer() {
        // Keep server running if started by Spring Boot, or stop on standalone suite finish
        if (ExecutionContextHolder.get() == null) {
            SERVER.stop();
        }
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {
        ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();
        if (ctx != null && ctx.stopRequested().get()) {
            throw new SkipException("Execution stopped cooperatively");
        }

        String browser = ctx != null ? ctx.browser() : System.getProperty("browser", "chrome");
        boolean headless = ctx != null ? ctx.headless() : Boolean.parseBoolean(System.getProperty("headless", "true"));
        String appVersion = ctx != null ? ctx.appVersion() : System.getProperty("app.version", "original");
        String externalBaseUrl = System.getProperty("sample.app.base-url", "");

        if (!externalBaseUrl.isBlank()) {
            this.baseUrl = externalBaseUrl.endsWith("/")
                    ? externalBaseUrl.substring(0, externalBaseUrl.length() - 1)
                    : externalBaseUrl;
        } else {
            this.baseUrl = SERVER.getBaseUrl(appVersion);
        }

        this.healingEnabled = ctx != null
                ? ctx.healingEnabled()
                : Boolean.parseBoolean(System.getProperty("healing.enabled", "false"));

        if (ctx == null) {
            ctx = ExecutionContextHolder.createDefault(
                    System.getProperty("autoheal.runId", ""),
                    "AutoHeal Suite",
                    appVersion,
                    browser,
                    headless,
                    healingEnabled,
                    null
            );
            ExecutionContextHolder.set(ctx);
        }

        this.driver = DriverFactory.createDriver(browser, headless);

        SettingsService settingsService = new SettingsService() {
            @Override
            public synchronized AutoHealSettings getSettings() {
                AutoHealSettings base = super.getSettings();
                return new AutoHealSettings(
                        healingEnabled, base.autoHealThreshold(), base.manualApprovalThreshold(),
                        base.ambiguityMargin(), base.maxRetries(), base.manualApprovalEnabled(),
                        base.browser(), base.headless(), base.weights()
                );
            }
        };
        this.autoHealEngine = new AutoHealEngine(
                new DOMAnalyzer(),
                new SimilarityCalculator(),
                new LocatorGenerator(),
                new HealingValidator(),
                new RetryHandler(),
                settingsService,
                new HistoryService(),
                new ElementProfiler()
        );
        String testName = method.getDeclaringClass().getSimpleName() + "." + method.getName();
        this.autoHealEngine.setExecutionContext(ctx.runId(), testName, ctx.eventSink());

        this.smartDriver = new SmartDriver(
                driver,
                new ElementProfiler(),
                new DiagnosticsCollector(),
                healingEnabled,
                autoHealEngine
        );
        log.info("Started WebDriver ({}, headless={}, healing={}) targeting {}", browser, headless, healingEnabled, baseUrl);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        try {
            if (result.getStatus() == ITestResult.FAILURE && driver != null) {
                Path p = captureFailureScreenshot(result.getMethod().getMethodName());
                ExecutionContextHolder.Context ctx = ExecutionContextHolder.get();
                if (p != null && ctx != null) {
                    ctx.currentTestScreenshots().add(p.getFileName().toString());
                }
            }
        } finally {
            if (driver != null) {
                driver.quit();
                driver = null;
            }
        }
    }

    protected Path captureFailureScreenshot(String testName) {
        try {
            Path screenshotsDir = AutoHealProperties.resolveDirectory("", "data").resolve("screenshots");
            Files.createDirectories(screenshotsDir);
            String fileName = testName + "_fail_" + Instant.now().toEpochMilli() + ".png";
            Path target = screenshotsDir.resolve(fileName);
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(target, png);
            log.info("Saved failure screenshot: {}", target);
            return target;
        } catch (Exception e) {
            log.warn("Failed to capture screenshot for {}: {}", testName, e.getMessage());
            return null;
        }
    }
}
