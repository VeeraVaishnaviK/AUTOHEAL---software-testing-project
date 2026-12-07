package com.autoheal.suites;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public class CheckoutTests extends BaseTest {

    @Test(groups = {"smoke", "checkout"})
    public void checkoutTest() {
        driver.get(baseUrl + "/checkout.html");
        smartDriver.type("checkout.fullName", By.id("fullName"), "Alice Tester");
        smartDriver.type("checkout.shippingAddress", By.id("shippingAddress"), "42 Automation Ave");
        smartDriver.select("checkout.paymentMethod", By.id("paymentMethod"), "CARD");
        smartDriver.click("checkout.placeOrderBtn", By.id("placeOrderBtn"));

        String confirmation = smartDriver.getText("checkout.orderConfirmation", By.id("orderConfirmation"));
        Assert.assertTrue(confirmation.contains("Order confirmed for Alice Tester"),
                "Expected order confirmation, got: " + confirmation);
    }
}
