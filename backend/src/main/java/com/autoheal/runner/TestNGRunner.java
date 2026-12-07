package com.autoheal.runner;

import com.autoheal.suites.CheckoutTests;
import com.autoheal.suites.LoginTests;
import com.autoheal.suites.RegistrationTests;
import com.autoheal.suites.SearchTests;
import org.testng.TestNG;
import org.testng.xml.XmlClass;
import org.testng.xml.XmlSuite;
import org.testng.xml.XmlTest;

import java.util.List;

/**
 * Programmatic TestNG runner for background worker execution.
 */
public class TestNGRunner {

    public void runSuite(ExecutionContextHolder.Context context) {
        ExecutionContextHolder.set(context);
        try {
            XmlSuite xmlSuite = new XmlSuite();
            xmlSuite.setName(context.suiteName());

            XmlTest xmlTest = new XmlTest(xmlSuite);
            xmlTest.setName("AutoHeal Execution - " + context.suiteName());
            xmlTest.setXmlClasses(resolveClasses(context.suiteName()));
            if ("smoke".equalsIgnoreCase(context.suiteName())) {
                xmlTest.addIncludedGroup("smoke");
            }

            TestNG testng = new TestNG();
            testng.setUseDefaultListeners(false);
            testng.setXmlSuites(List.of(xmlSuite));
            testng.addListener(new AutoHealTestListener());
            testng.run();
        } finally {
            ExecutionContextHolder.clear();
        }
    }

    public static int estimateTestCount(String suiteName) {
        if (suiteName == null) return 5;
        return switch (suiteName.trim().toLowerCase()) {
            case "login" -> 2;
            case "registration", "search", "checkout" -> 1;
            case "smoke" -> 3;
            default -> 5;
        };
    }

    private List<XmlClass> resolveClasses(String suiteName) {
        String s = suiteName == null ? "all" : suiteName.trim().toLowerCase();
        return switch (s) {
            case "login" -> List.of(new XmlClass(LoginTests.class));
            case "registration" -> List.of(new XmlClass(RegistrationTests.class));
            case "search" -> List.of(new XmlClass(SearchTests.class));
            case "checkout" -> List.of(new XmlClass(CheckoutTests.class));
            default -> List.of(
                    new XmlClass(LoginTests.class),
                    new XmlClass(RegistrationTests.class),
                    new XmlClass(SearchTests.class),
                    new XmlClass(CheckoutTests.class)
            );
        };
    }
}
