package com.autoheal.tests;

import com.autoheal.config.AutoHealProperties;
import com.autoheal.engine.SmartDriver;
import com.autoheal.runner.DriverFactory;
import com.autoheal.runner.SampleAppServer;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

public abstract class BaseTest {

    private static final Logger log = LoggerFactory.getLogger(BaseTest.class);
    private static final SampleAppServer SERVER = new SampleAppServer();

    protected WebDriver driver;
    protected SmartDriver smartDriver;
    protected String baseUrl;
    protected boolean healingEnabled;

    @BeforeSuite(alwaysRun = true)
    public void startSampleAppServer() throws IOException {
        String externalBaseUrl = System.getProperty("sample.app.base-url", "");
        if (externalBaseUrl.isBlank()) {
            SERVER.startIfNeeded();
        }
    }

    @AfterSuite(alwaysRun = true)
    public void stopSampleAppServer() {
        SERVER.stop();
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        String browser = System.getProperty("browser", "chrome");
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));
        String appVersion = System.getProperty("app.version", "original");
        String externalBaseUrl = System.getProperty("sample.app.base-url", "");

        if (!externalBaseUrl.isBlank()) {
            this.baseUrl = externalBaseUrl.endsWith("/")
                    ? externalBaseUrl.substring(0, externalBaseUrl.length() - 1)
                    : externalBaseUrl;
        } else {
            this.baseUrl = SERVER.getBaseUrl(appVersion);
        }

        this.healingEnabled = Boolean.parseBoolean(System.getProperty("healing.enabled", "false"));
        this.driver = DriverFactory.createDriver(browser, headless);
        this.smartDriver = new SmartDriver(driver, healingEnabled);
        log.info("Started WebDriver ({}, headless={}, healing={}) targeting {}", browser, headless, healingEnabled, baseUrl);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        try {
            if (result.getStatus() == ITestResult.FAILURE && driver != null) {
                captureFailureScreenshot(result.getMethod().getMethodName());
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
