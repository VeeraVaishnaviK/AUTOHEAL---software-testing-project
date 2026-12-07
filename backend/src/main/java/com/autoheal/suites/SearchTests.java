package com.autoheal.suites;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SearchTests extends BaseTest {

    @Test(groups = {"smoke", "search"})
    public void searchAndAddToCartTest() {
        driver.get(baseUrl + "/search.html");
        smartDriver.type("search.queryInput", By.id("searchInput"), "Keyboard");
        smartDriver.select("search.categoryFilter", By.id("categoryFilter"), "Accessories");
        smartDriver.click("search.submitBtn", By.id("searchBtn"));

        String status = smartDriver.getText("search.statusText", By.id("searchStatus"));
        Assert.assertTrue(status.contains("1 product(s) found"),
                "Expected 1 product found, got: " + status);

        smartDriver.click("search.addToCartBtn", By.cssSelector(".add-to-cart-btn"));
        String cartMsg = smartDriver.getText("search.statusText", By.id("searchStatus"));
        Assert.assertTrue(cartMsg.contains("Added Mechanical Keyboard to cart"),
                "Expected add-to-cart confirmation, got: " + cartMsg);
    }
}
