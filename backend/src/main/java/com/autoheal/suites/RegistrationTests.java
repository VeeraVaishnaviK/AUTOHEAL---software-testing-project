package com.autoheal.suites;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public class RegistrationTests extends BaseTest {

    @Test(groups = {"regression", "registration"})
    public void registrationTest() {
        driver.get(baseUrl + "/register.html");
        smartDriver.type("register.username", By.id("regUsername"), "newuser");
        smartDriver.type("register.email", By.id("regEmail"), "newuser@example.com");
        smartDriver.type("register.password", By.id("regPassword"), "secret123");
        smartDriver.click("register.submit", By.id("registerBtn"));

        String success = smartDriver.getText("register.successBanner", By.id("regSuccess"));
        Assert.assertTrue(success.contains("Registration successful for newuser"),
                "Expected registration confirmation, got: " + success);
    }
}
