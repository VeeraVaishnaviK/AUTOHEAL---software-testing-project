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
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class AutoHealEngineUnitTests {

    private final SimilarityCalculator calculator = new SimilarityCalculator();
    private final HealingValidator validator = new HealingValidator();
    private final RetryHandler retryHandler = new RetryHandler();

    @Test(groups = {"unit"})
    public void similarityCalculatorRenormalizesMissingAttributes() {
        ElementProfile orig = new ElementProfile(
                "login.username", "id", "username", "input", "text",
                "username", "username", List.of(), "Enter your username",
                "", "Username", "Username", "form#loginForm", IntendedAction.TYPE
        );
        ElementProfile cand = new ElementProfile(
                "login.username", "id", "user_email", "input", "text",
                "user_email", "user_email", List.of(), "Enter your username",
                "", "Username", "Username", "form#authForm", IntendedAction.TYPE
        );

        SimilarityCalculator.ScoreResult result = calculator.calculate(orig, cand, AutoHealSettings.defaults());
        // classList & text are missing on both sides -> excluded & renormalized
        Assert.assertTrue(result.breakdown().stream().anyMatch(b -> b.attribute().equals("classList") && b.excluded()),
                "Mutually missing classList should be excluded");
        Assert.assertTrue(result.totalScore() >= 50.0, "Expected high similarity, got: " + result.totalScore());
    }

    @Test(groups = {"unit"})
    public void similarityCalculatorTokenizesCamelCaseAndSnakeCase() {
        var tokens = SimilarityCalculator.tokenizeIdentifier("user_loginBtn");
        Assert.assertTrue(tokens.contains("user"));
        Assert.assertTrue(tokens.contains("login"));
        Assert.assertTrue(tokens.contains("btn"));
    }

    @Test(groups = {"unit"})
    public void healingValidatorRejectsHiddenDisabledAndIncompatible() {
        ElementProfile orig = new ElementProfile(
                "login.password", "id", "password", "input", "password",
                "password", "password", List.of(), "Enter your password",
                "", "Password", "Password", "form", IntendedAction.TYPE
        );
        ElementProfile buttonCand = new ElementProfile(
                "login.password", "id", "signInBtn", "button", "submit",
                "signInBtn", "signInBtn", List.of(), "", "Login", "Login", "", "form", IntendedAction.TYPE
        );

        var hidden = validator.validateOffline(1, false, true, orig, orig);
        Assert.assertFalse(hidden.allPassed(), "Hidden candidate must fail validation");

        var disabled = validator.validateOffline(1, true, false, orig, orig);
        Assert.assertFalse(disabled.allPassed(), "Disabled candidate must fail validation");

        var ambiguousCount = validator.validateOffline(2, true, true, orig, orig);
        Assert.assertFalse(ambiguousCount.allPassed(), "Non-unique candidate must fail validation");

        var wrongType = validator.validateOffline(1, true, true, orig, buttonCand);
        Assert.assertFalse(wrongType.allPassed(), "Button candidate must fail for TYPE action");
    }

    @Test(groups = {"unit"})
    public void retryHandlerEnforcesHardCapOfOneRetry() {
        AtomicInteger calls = new AtomicInteger(0);
        AutoHealSettings fiveRetries = new AutoHealSettings(
                true, 85, 70, 5, 5, true, "chrome", true, AutoHealSettings.defaults().weights()
        );

        var outcome = retryHandler.retryOnce(By.id("user_email"), fiveRetries, by -> {
            calls.incrementAndGet();
            throw new RuntimeException("Simulated retry failure");
        });

        Assert.assertFalse(outcome.succeeded());
        Assert.assertEquals(calls.get(), 1, "RetryHandler must never retry more than once");
    }

    @Test(groups = {"unit"})
    public void engineHealsModifiedLoginHtmlAndRejectsAmbiguousOrMissing() throws Exception {
        var tmpDir = Files.createTempDirectory("autoheal-unit");
        AutoHealEngine engine = new AutoHealEngine(
                new DOMAnalyzer(), calculator, new LocatorGenerator(), validator, retryHandler,
                new SettingsService(tmpDir.resolve("settings.json")),
                new HistoryService(tmpDir),
                new ElementProfiler(tmpDir.resolve("profiles.json"))
        );

        String modifiedHtml = """
                <html><body>
                  <form id="authForm">
                    <label for="user_email">Username</label>
                    <input id="user_email" name="username" class="form-input" type="text" placeholder="Enter your username" aria-label="Username" />
                    <label for="user_password">Password</label>
                    <input id="user_password" name="password" class="form-input" type="password" placeholder="Enter your password" aria-label="Password" />
                    <button id="signInBtn" name="loginBtn" class="btn-primary" type="submit" aria-label="Login">Login</button>
                  </form>
                </body></html>
                """;

        ElementProfile origBtn = new ElementProfile(
                "login.submit", "id", "loginBtn", "button", "submit",
                "loginBtn", "loginBtn", List.of("btn-primary"), "", "Login", "Login", "", "form#loginForm", IntendedAction.CLICK
        );

        var btnOutcome = engine.evaluateCandidates(null, modifiedHtml, origBtn, AutoHealSettings.defaults());
        Assert.assertEquals(btnOutcome.decision(), HealingDecision.AUTO_HEAL,
                "Expected AUTO_HEAL for signInBtn, reason: " + btnOutcome.reason());
        Assert.assertEquals(btnOutcome.bestLocator().value(), "signInBtn");

        // Ambiguous fixture: two near-identical buttons
        String ambiguousHtml = """
                <html><body>
                  <button id="submitPrimary" name="submitBtn" type="submit" aria-label="Submit">Submit</button>
                  <button id="submitSecondary" name="submitBtn" type="submit" aria-label="Submit">Submit</button>
                </body></html>
                """;
        ElementProfile origSubmit = new ElementProfile(
                "form.submit", "id", "submitBtn", "button", "submit",
                "submitBtn", "submitBtn", List.of(), "", "Submit", "Submit", "", "form", IntendedAction.CLICK
        );
        var ambOutcome = engine.evaluateCandidates(null, ambiguousHtml, origSubmit, AutoHealSettings.defaults());
        Assert.assertEquals(ambOutcome.decision(), HealingDecision.REJECTED);
        Assert.assertTrue(ambOutcome.reason().contains("AMBIGUOUS"), "Expected AMBIGUOUS rejection, got: " + ambOutcome.reason());

        // Removed element fixture: no compatible candidates
        String emptyHtml = "<html><body><p>Nothing here</p></body></html>";
        var missingOutcome = engine.evaluateCandidates(null, emptyHtml, origSubmit, AutoHealSettings.defaults());
        Assert.assertEquals(missingOutcome.decision(), HealingDecision.REJECTED);
    }
}
