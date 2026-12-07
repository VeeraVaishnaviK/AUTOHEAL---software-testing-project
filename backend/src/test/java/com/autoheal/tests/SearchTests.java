package com.autoheal.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.Select;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SearchTests extends BaseTest {

    @Test(groups = {"smoke", "search"})
    public void searchAndAddToCartTest() {
        driver.get(baseUrl + "/search.html");
        driver.findElement(By.id("searchInput")).sendKeys("Keyboard");
        new Select(driver.findElement(By.id("categoryFilter"))).selectByValue("Accessories");
        driver.findElement(By.id("searchBtn")).click();

        String status = driver.findElement(By.id("searchStatus")).getText();
        Assert.assertTrue(status.contains("1 product(s) found"),
                "Expected 1 product found, got: " + status);

        driver.findElement(By.cssSelector(".add-to-cart-btn")).click();
        String cartMsg = driver.findElement(By.id("searchStatus")).getText();
        Assert.assertTrue(cartMsg.contains("Added Mechanical Keyboard to cart"),
                "Expected add-to-cart confirmation, got: " + cartMsg);
    }
}
