package com.autoheal.tests;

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
        driver.findElement(By.id("username")).sendKeys("testuser");
        driver.findElement(By.id("password")).sendKeys("password123");
        driver.findElement(By.id("loginBtn")).click();

        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.urlContains("dashboard.html"));

        String welcome = driver.findElement(By.id("welcomeBanner")).getText();
        Assert.assertTrue(welcome.contains("Welcome, testuser"),
                "Expected welcome banner to greet testuser, got: " + welcome);
    }

    @Test(groups = {"regression", "login"})
    public void invalidLoginTest() {
        driver.get(baseUrl + "/index.html");
        driver.findElement(By.id("username")).sendKeys("testuser");
        driver.findElement(By.id("password")).sendKeys("wrongpass");
        driver.findElement(By.id("loginBtn")).click();

        String error = driver.findElement(By.id("loginError")).getText();
        Assert.assertTrue(error.contains("Invalid username or password"),
                "Expected invalid credentials error, got: " + error);
    }
}
