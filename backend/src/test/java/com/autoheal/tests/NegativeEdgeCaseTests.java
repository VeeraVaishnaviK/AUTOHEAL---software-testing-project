package com.autoheal.tests;

import com.autoheal.engine.AutoHealEngine;
import com.autoheal.engine.DOMAnalyzer;
import com.autoheal.engine.ElementProfiler;
import com.autoheal.engine.HealingValidator;
import com.autoheal.engine.LocatorGenerator;
import com.autoheal.engine.RetryHandler;
import com.autoheal.engine.SimilarityCalculator;
import com.autoheal.model.AutoHealSettings;
import com.autoheal.model.ElementProfile;
import com.autoheal.model.HealingDecision;
import com.autoheal.model.IntendedAction;
import com.autoheal.service.HistoryService;
import com.autoheal.service.SettingsService;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Negative and edge-case tests verifying all safety gates, ambiguity rejection,
 * misleading candidate rejection, and retry-cap enforcement.
 */
public class NegativeEdgeCaseTests {

    private AutoHealEngine engine;
    private HealingValidator validator;
    private RetryHandler retryHandler;

    @BeforeClass
    public void init() throws Exception {
        Path tmpDir = Files.createTempDirectory("autoheal-neg");
        validator = new HealingValidator();
        retryHandler = new RetryHandler();
        engine = new AutoHealEngine(
                new DOMAnalyzer(),
                new SimilarityCalculator(),
                new LocatorGenerator(),
                validator,
                retryHandler,
                new SettingsService(tmpDir.resolve("settings.json")),
                new HistoryService(tmpDir),
                new ElementProfiler(tmpDir.resolve("profiles.json"))
        );
    }

    @Test(groups = {"unit", "negative"})
    public void rejectsWhenElementRemovedEntirely() {
        String html = "<html><body><div>No matching controls</div></body></html>";
        ElementProfile orig = new ElementProfile(
                "login.username", "id", "username", "input", "text",
                "username", "username", List.of("form-input"), "Enter your username",
                "", "Username", "Username", "form", IntendedAction.TYPE
        );
        var outcome = engine.evaluateCandidates(null, html, orig, AutoHealSettings.defaults());
        Assert.assertEquals(outcome.decision(), HealingDecision.REJECTED);
    }

    @Test(groups = {"unit", "negative"})
    public void rejectsNearIdenticalAmbiguousCandidates() {
        String html = """
                <html><body>
                  <button id="payNowPrimary" name="payBtn" class="btn-primary" type="submit" aria-label="Pay Now">Pay Now</button>
                  <button id="payNowSecondary" name="payBtn" class="btn-primary" type="submit" aria-label="Pay Now">Pay Now</button>
                </body></html>
                """;
        ElementProfile orig = new ElementProfile(
                "checkout.pay", "id", "payBtn", "button", "submit",
                "payBtn", "payBtn", List.of("btn-primary"), "", "Pay Now", "Pay Now", "", "form", IntendedAction.CLICK
        );
        var outcome = engine.evaluateCandidates(null, html, orig, AutoHealSettings.defaults());
        Assert.assertEquals(outcome.decision(), HealingDecision.REJECTED);
        Assert.assertTrue(outcome.reason().contains("AMBIGUOUS"));
    }

    @Test(groups = {"unit", "negative"})
    public void rejectsHiddenAndDisabledCandidates() {
        ElementProfile orig = new ElementProfile(
                "login.submit", "id", "loginBtn", "button", "submit",
                "loginBtn", "loginBtn", List.of("btn-primary"), "", "Login", "Login", "", "form", IntendedAction.CLICK
        );
        var hidden = validator.validateOffline(1, false, true, orig, orig);
        Assert.assertFalse(hidden.allPassed());
        Assert.assertTrue(hidden.gates().stream().anyMatch(g -> g.gateName().equals("VISIBILITY") && !g.passed()));

        var disabled = validator.validateOffline(1, true, false, orig, orig);
        Assert.assertFalse(disabled.allPassed());
        Assert.assertTrue(disabled.gates().stream().anyMatch(g -> g.gateName().equals("ENABLED") && !g.passed()));
    }

    @Test(groups = {"unit", "negative"})
    public void rejectsTextMatchWithWrongElementTypeAndMisleadingAction() {
        ElementProfile origText = new ElementProfile(
                "search.queryInput", "id", "searchInput", "input", "text",
                "searchInput", "searchInput", List.of(), "Search", "", "Search", "", "div", IntendedAction.TYPE
        );
        ElementProfile misleadingButton = new ElementProfile(
                "search.queryInput", "id", "searchBtn", "button", "submit",
                "searchBtn", "searchInput", List.of(), "", "Search", "Search", "", "div", IntendedAction.TYPE
        );
        var res = validator.validateOffline(1, true, true, origText, misleadingButton);
        Assert.assertFalse(res.allPassed());
        Assert.assertTrue(res.gates().stream().anyMatch(g -> g.gateName().equals("ACTION_COMPATIBILITY") && !g.passed()));
        Assert.assertTrue(res.gates().stream().anyMatch(g -> g.gateName().equals("SEMANTIC_COMPATIBILITY") && !g.passed()));
    }

    @Test(groups = {"unit", "negative"})
    public void retryFailureDoesNotLoopAndPreservesFailure() {
        AtomicInteger attempts = new AtomicInteger(0);
        var outcome = retryHandler.retryOnce(By.id("signInBtn"), AutoHealSettings.defaults(), by -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("Element intercepted during retry");
        });
        Assert.assertFalse(outcome.succeeded());
        Assert.assertEquals(outcome.status(), "RETRY_FAILED");
        Assert.assertEquals(attempts.get(), 1);
    }
}
