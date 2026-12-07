package com.autoheal.tests;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public class RegistrationTests extends BaseTest {

    @Test(groups = {"regression", "registration"})
    public void registrationTest() {
        driver.get(baseUrl + "/register.html");
        driver.findElement(By.id("regUsername")).sendKeys("newuser");
        driver.findElement(By.id("regEmail")).sendKeys("newuser@example.com");
        driver.findElement(By.id("regPassword")).sendKeys("secret123");
        driver.findElement(By.id("registerBtn")).click();

        String success = driver.findElement(By.id("regSuccess")).getText();
        Assert.assertTrue(success.contains("Registration successful for newuser"),
                "Expected registration confirmation, got: " + success);
    }
}
