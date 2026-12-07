package com.autoheal.model;

import java.util.LinkedHashMap;
import java.util.Map;

public record AutoHealSettings(
        boolean healingEnabled,
        int autoHealThreshold,
        int manualApprovalThreshold,
        int ambiguityMargin,
        int maxRetries,
        boolean manualApprovalEnabled,
        String browser,
        boolean headless,
        Map<String, Integer> weights
) {
    public static AutoHealSettings defaults() {
        Map<String, Integer> defaultWeights = new LinkedHashMap<>();
        defaultWeights.put("id", 20);
        defaultWeights.put("name", 15);
        defaultWeights.put("tag", 10);
        defaultWeights.put("classList", 10);
        defaultWeights.put("placeholder", 15);
        defaultWeights.put("text", 15);
        defaultWeights.put("ariaLabel", 10);
        defaultWeights.put("inputType", 5);
        return new AutoHealSettings(
                true,
                85,
                70,
                5,
                1,
                true,
                "chrome",
                true,
                defaultWeights
        );
    }

    public int effectiveMaxRetries() {
        return Math.min(Math.max(maxRetries, 0), 1);
    }
}
