package com.autoheal.model;

public record AttributeScoreBreakdown(
        String attribute,
        String originalValue,
        String candidateValue,
        int configuredWeight,
        double similarity,
        double weightedScore,
        double maxPoints,
        boolean excluded
) {
}
