package com.autoheal.engine;

import com.autoheal.model.ElementProfile;
import com.autoheal.model.GateCheckResult;
import com.autoheal.model.IntendedAction;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Safety gates that must ALL pass before any healing candidate is accepted.
 */
public class HealingValidator {

    private static final Set<String> NON_TEXT_INPUT_TYPES = Set.of(
            "hidden", "submit", "button", "reset", "checkbox", "radio", "file", "image"
    );

    public record ValidationResult(boolean allPassed, List<GateCheckResult> gates) {
    }

    public ValidationResult validate(WebDriver driver, By proposedBy, ElementProfile original, ElementProfile candidate) {
        List<GateCheckResult> gates = new ArrayList<>();
        IntendedAction action = original.intendedAction() == null ? IntendedAction.CLICK : original.intendedAction();

        // Gate 1: Uniqueness
        List<WebElement> matches = driver != null ? driver.findElements(proposedBy) : List.of();
        boolean unique = driver == null ? true : matches.size() == 1;
        gates.add(new GateCheckResult(
                "UNIQUENESS",
                unique,
                driver == null ? "Offline DOM check" : "Matched " + matches.size() + " element(s)"
        ));

        WebElement el = (driver != null && unique) ? matches.get(0) : null;

        // Gate 2: Visibility
        boolean visible = el == null ? (driver == null) : el.isDisplayed();
        gates.add(new GateCheckResult(
                "VISIBILITY",
                visible,
                visible ? "Element is visible" : "Element is hidden or not displayed"
        ));

        // Gate 3: Enabledness (when action requires interaction)
        boolean needsEnabled = action == IntendedAction.CLICK || action == IntendedAction.TYPE || action == IntendedAction.SELECT;
        boolean enabled = !needsEnabled || el == null || el.isEnabled();
        gates.add(new GateCheckResult(
                "ENABLED",
                enabled,
                enabled ? "Element is enabled for " + action : "Element is disabled"
        ));

        // Gate 4: Tag/type compatible with intended action
        boolean tagCompatible = isActionCompatible(action, candidate);
        gates.add(new GateCheckResult(
                "ACTION_COMPATIBILITY",
                tagCompatible,
                "Tag <" + candidate.tag() + "> type='" + candidate.inputType() + "' for action " + action
        ));

        // Gate 5: Semantic compatibility with original profile
        boolean semanticCompatible = isSemanticallyCompatible(original, candidate);
        gates.add(new GateCheckResult(
                "SEMANTIC_COMPATIBILITY",
                semanticCompatible,
                semanticCompatible
                        ? "Compatible with original <" + original.tag() + ">"
                        : "Semantic mismatch: original <" + original.tag() + " type=" + original.inputType()
                        + "> vs candidate <" + candidate.tag() + " type=" + candidate.inputType() + ">"
        ));

        boolean allPassed = gates.stream().allMatch(GateCheckResult::passed);
        return new ValidationResult(allPassed, gates);
    }

    /**
     * Offline validation helper for unit tests without a live WebDriver.
     */
    public ValidationResult validateOffline(int matchCount, boolean visible, boolean enabled,
                                            ElementProfile original, ElementProfile candidate) {
        List<GateCheckResult> gates = new ArrayList<>();
        IntendedAction action = original.intendedAction() == null ? IntendedAction.CLICK : original.intendedAction();

        gates.add(new GateCheckResult("UNIQUENESS", matchCount == 1, "Matched " + matchCount + " element(s)"));
        gates.add(new GateCheckResult("VISIBILITY", visible, visible ? "Element is visible" : "Element is hidden"));
        boolean needsEnabled = action == IntendedAction.CLICK || action == IntendedAction.TYPE || action == IntendedAction.SELECT;
        boolean enabledOk = !needsEnabled || enabled;
        gates.add(new GateCheckResult("ENABLED", enabledOk, enabledOk ? "Element enabled" : "Element disabled"));
        boolean tagOk = isActionCompatible(action, candidate);
        gates.add(new GateCheckResult("ACTION_COMPATIBILITY", tagOk, "Tag <" + candidate.tag() + "> for " + action));
        boolean semanticOk = isSemanticallyCompatible(original, candidate);
        gates.add(new GateCheckResult("SEMANTIC_COMPATIBILITY", semanticOk,
                semanticOk ? "Semantically compatible" : "Semantic mismatch"));

        boolean allPassed = gates.stream().allMatch(GateCheckResult::passed);
        return new ValidationResult(allPassed, gates);
    }

    public boolean isActionCompatible(IntendedAction action, ElementProfile candidate) {
        String tag = candidate.tag() == null ? "" : candidate.tag().toLowerCase();
        String type = candidate.inputType() == null ? "" : candidate.inputType().toLowerCase();
        return switch (action) {
            case TYPE -> ("input".equals(tag) && !NON_TEXT_INPUT_TYPES.contains(type)) || "textarea".equals(tag);
            case SELECT -> "select".equals(tag);
            case CLICK -> "button".equals(tag) || "a".equals(tag)
                    || ("input".equals(tag) && Set.of("submit", "button", "reset", "checkbox", "radio").contains(type));
            case GET_TEXT, IS_DISPLAYED -> true;
        };
    }

    public boolean isSemanticallyCompatible(ElementProfile original, ElementProfile candidate) {
        String origTag = original.tag() == null ? "" : original.tag().toLowerCase();
        String candTag = candidate.tag() == null ? "" : candidate.tag().toLowerCase();
        String origType = original.inputType() == null ? "" : original.inputType().toLowerCase();
        String candType = candidate.inputType() == null ? "" : candidate.inputType().toLowerCase();

        if ("select".equals(origTag) && !"select".equals(candTag)) {
            return false;
        }
        if ("button".equals(origTag) && "input".equals(candTag) && !Set.of("submit", "button", "reset").contains(candType)) {
            return false;
        }
        if ("input".equals(origTag) && "button".equals(candTag) && !Set.of("submit", "button", "reset").contains(origType)) {
            return false;
        }
        if ("password".equals(origType) && !candType.isEmpty() && !"password".equals(candType)) {
            return false;
        }
        return true;
    }
}
