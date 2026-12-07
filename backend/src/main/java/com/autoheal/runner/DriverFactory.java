package com.autoheal.runner;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import java.time.Duration;

/**
 * Creates isolated WebDriver instances per test execution/worker.
 * Never shares a WebDriver across parallel tests.
 */
public final class DriverFactory {

    private DriverFactory() {
    }

    public static WebDriver createDriver(String browser, boolean headless) {
        String normalized = browser == null ? "chrome" : browser.trim().toLowerCase();
        WebDriver driver;
        switch (normalized) {
            case "firefox" -> {
                FirefoxOptions options = new FirefoxOptions();
                if (headless) {
                    options.addArguments("-headless");
                }
                driver = new FirefoxDriver(options);
            }
            case "edge" -> {
                EdgeOptions options = new EdgeOptions();
                if (headless) {
                    options.addArguments("--headless=new");
                }
                options.addArguments("--window-size=1440,900");
                driver = new EdgeDriver(options);
            }
            default -> {
                String chromeDriverPath = System.getenv("CHROMEDRIVER_PATH");
                if (chromeDriverPath != null && !chromeDriverPath.isBlank()) {
                    System.setProperty("webdriver.chrome.driver", chromeDriverPath);
                }
                ChromeOptions options = new ChromeOptions();
                String chromeBin = System.getenv("CHROME_BIN");
                if (chromeBin != null && !chromeBin.isBlank()) {
                    options.setBinary(chromeBin);
                }
                if (headless) {
                    options.addArguments("--headless=new");
                }
                options.addArguments("--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu", "--window-size=1440,900");
                driver = new ChromeDriver(options);
            }
        }
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(20));
        return driver;
    }
}
