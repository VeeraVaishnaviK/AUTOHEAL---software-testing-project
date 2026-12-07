package com.autoheal.engine;

import org.openqa.selenium.By;

/**
 * Healing-aware element interaction contract used by all tests.
 */
public interface ElementActions {

    void click(String logicalName, By locator);

    void type(String logicalName, By locator, String text);

    void select(String logicalName, By locator, String value);

    String getText(String logicalName, By locator);

    boolean isDisplayed(String logicalName, By locator);
}
