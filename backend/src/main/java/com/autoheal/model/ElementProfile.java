package com.autoheal.model;

import java.util.List;

/**
 * Captures the structural and semantic fingerprint of a target UI element.
 */
public record ElementProfile(
        String logicalName,
        String locatorStrategy,
        String locatorValue,
        String tag,
        String inputType,
        String id,
        String name,
        List<String> classList,
        String placeholder,
        String visibleText,
        String ariaLabel,
        String nearbyLabelText,
        String parentContext,
        IntendedAction intendedAction
) {
    public ElementProfile withIntendedAction(IntendedAction action) {
        return new ElementProfile(
                logicalName, locatorStrategy, locatorValue, tag, inputType,
                id, name, classList, placeholder, visibleText, ariaLabel,
                nearbyLabelText, parentContext, action
        );
    }
}
