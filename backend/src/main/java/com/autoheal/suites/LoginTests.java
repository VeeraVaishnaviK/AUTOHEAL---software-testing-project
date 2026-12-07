package com.autoheal.suites;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class LoginTests extends BaseTest {

    @Test(groups = {"smoke", "login"})
    public void validLoginTest() {
        driver.get(baseUrl + "/index.html");
        smartDriver.type("login.username", By.id("username"), "testuser");
        smartDriver.type("login.password", By.id("password"), "password123");
        smartDriver.click("login.submit", By.id("loginBtn"));

        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.urlContains("dashboard.html"));

        String welcome = smartDriver.getText("dashboard.welcomeBanner", By.id("welcomeBanner"));
        Assert.assertTrue(welcome.contains("Welcome, testuser"),
                "Expected welcome banner to greet testuser, got: " + welcome);
    }

    @Test(groups = {"regression", "login"})
    public void invalidLoginTest() {
        driver.get(baseUrl + "/index.html");
        smartDriver.type("login.username", By.id("username"), "testuser");
        smartDriver.type("login.password", By.id("password"), "wrongpass");
        smartDriver.click("login.submit", By.id("loginBtn"));

        String error = smartDriver.getText("login.errorBanner", By.id("loginError"));
        Assert.assertTrue(error.contains("Invalid username or password"),
                "Expected invalid credentials error, got: " + error);
    }
}
