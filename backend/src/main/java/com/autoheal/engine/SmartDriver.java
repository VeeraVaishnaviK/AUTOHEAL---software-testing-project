package com.autoheal.engine;

import com.autoheal.model.ElementProfile;
import com.autoheal.model.IntendedAction;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Function;

/**
 * Healing-aware wrapper around WebDriver element interactions.
 * Captures ElementProfile before interactions and diagnostics on supported failures.
 */
public class SmartDriver implements ElementActions {

    private static final Logger log = LoggerFactory.getLogger(SmartDriver.class);

    public interface HealingSupport {
        By attemptHeal(WebDriver driver, ElementProfile failedProfile, DiagnosticsCollector.DiagnosticsArtifact diagnostics,
                       String failureReason, Function<By, Void> retryAction);
    }

    private final WebDriver driver;
    private final ElementProfiler profiler;
    private final DiagnosticsCollector diagnosticsCollector;
    private final boolean healingEnabled;
    private final HealingSupport healingSupport;

    public SmartDriver(WebDriver driver, boolean healingEnabled) {
        this(driver, new ElementProfiler(), new DiagnosticsCollector(), healingEnabled, null);
    }

    public SmartDriver(WebDriver driver, ElementProfiler profiler, DiagnosticsCollector diagnosticsCollector,
                       boolean healingEnabled, HealingSupport healingSupport) {
        this.driver = driver;
        this.profiler = profiler;
        this.diagnosticsCollector = diagnosticsCollector;
        this.healingEnabled = healingEnabled;
        this.healingSupport = healingSupport;
    }

    @Override
    public void click(String logicalName, By locator) {
        execute(logicalName, locator, IntendedAction.CLICK, el -> {
            el.click();
            return null;
        });
    }

    @Override
    public void type(String logicalName, By locator, String text) {
        execute(logicalName, locator, IntendedAction.TYPE, el -> {
            el.clear();
            el.sendKeys(text);
            return null;
        });
    }

    @Override
    public void select(String logicalName, By locator, String value) {
        execute(logicalName, locator, IntendedAction.SELECT, el -> {
            new Select(el).selectByValue(value);
            return null;
        });
    }

    @Override
    public String getText(String logicalName, By locator) {
        return execute(logicalName, locator, IntendedAction.GET_TEXT, WebElement::getText);
    }

    @Override
    public boolean isDisplayed(String logicalName, By locator) {
        return execute(logicalName, locator, IntendedAction.IS_DISPLAYED, WebElement::isDisplayed);
    }

    public WebDriver getRawDriver() {
        return driver;
    }

    private <T> T execute(String logicalName, By locator, IntendedAction action, Function<WebElement, T> operation) {
        try {
            WebElement element = driver.findElement(locator);
            profiler.captureAndCache(driver, element, logicalName, locator, action);
            return performWithStaleRetry(locator, element, operation);
        } catch (NoSuchElementException | StaleElementReferenceException | ElementNotInteractableException | TimeoutException ex) {
            return handleFailure(logicalName, locator, action, operation, ex);
        }
    }

    private <T> T performWithStaleRetry(By locator, WebElement initialElement, Function<WebElement, T> operation) {
        try {
            return operation.apply(initialElement);
        } catch (StaleElementReferenceException stale) {
            log.debug("StaleElementReferenceException on {}, re-finding once before healing", locator);
            WebElement refound = driver.findElement(locator);
            return operation.apply(refound);
        }
    }

    private <T> T handleFailure(String logicalName, By locator, IntendedAction action,
                                Function<WebElement, T> operation, RuntimeException originalEx) {
        log.warn("Interaction failed for '{}' ({}) [{}]: {}", logicalName, locator, action, originalEx.getMessage());
        DiagnosticsCollector.DiagnosticsArtifact diagnostics = diagnosticsCollector.capture(driver, logicalName);
        ElementProfile failedProfile = profiler.getOrFallback(logicalName, locator, action);

        if (healingEnabled && healingSupport != null) {
            @SuppressWarnings("unchecked")
            final Object[] resultHolder = new Object[1];
            By healedBy = healingSupport.attemptHeal(
                    driver,
                    failedProfile,
                    diagnostics,
                    originalEx.getClass().getSimpleName() + ": " + originalEx.getMessage(),
                    retryBy -> {
                        WebElement healedElement = driver.findElement(retryBy);
                        resultHolder[0] = operation.apply(healedElement);
                        return null;
                    }
            );
            if (healedBy != null) {
                log.info("AutoHeal succeeded for '{}' using {}", logicalName, healedBy);
                return (T) resultHolder[0];
            }
        }

        String diagMsg = String.format(
                "SmartDriver failure for '%s' (%s, action=%s). Screenshot=%s, DOM=%s. Cause: %s",
                logicalName, locator, action, diagnostics.screenshotFileName(),
                diagnostics.domSnapshotFileName(), originalEx.getMessage()
        );
        throw new RuntimeException(diagMsg, originalEx);
    }
}
