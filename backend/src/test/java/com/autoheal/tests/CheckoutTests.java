package com.autoheal.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.Select;
import org.testng.Assert;
import org.testng.annotations.Test;

public class CheckoutTests extends BaseTest {

    @Test(groups = {"smoke", "checkout"})
    public void checkoutTest() {
        driver.get(baseUrl + "/checkout.html");
        driver.findElement(By.id("fullName")).sendKeys("Alice Tester");
        driver.findElement(By.id("shippingAddress")).sendKeys("42 Automation Ave");
        new Select(driver.findElement(By.id("paymentMethod"))).selectByValue("CARD");
        driver.findElement(By.id("placeOrderBtn")).click();

        String confirmation = driver.findElement(By.id("orderConfirmation")).getText();
        Assert.assertTrue(confirmation.contains("Order confirmed for Alice Tester"),
                "Expected order confirmation, got: " + confirmation);
    }
}
