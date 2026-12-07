package com.autoheal.engine;

import com.autoheal.model.AutoHealSettings;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Function;

/**
 * Executes at most ONE controlled retry with the healed locator (hard cap = 1).
 */
public class RetryHandler {

    private static final Logger log = LoggerFactory.getLogger(RetryHandler.class);

    public record RetryOutcome(boolean succeeded, String status, String detail) {
    }

    public RetryOutcome retryOnce(By healedLocator, AutoHealSettings settings, Function<By, Void> retryAction) {
        int limit = settings == null ? 1 : settings.effectiveMaxRetries();
        if (limit < 1) {
            return new RetryOutcome(false, "SKIPPED", "Retry disabled by maxRetries=0");
        }
        // Hard cap: execute at most 1 attempt, never loop
        try {
            retryAction.apply(healedLocator);
            return new RetryOutcome(true, "RETRY_PASSED", "Action succeeded on single controlled retry");
        } catch (Throwable ex) {
            log.warn("Controlled retry failed for {}: {}", healedLocator, ex.getMessage());
            return new RetryOutcome(false, "RETRY_FAILED", ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }
}
