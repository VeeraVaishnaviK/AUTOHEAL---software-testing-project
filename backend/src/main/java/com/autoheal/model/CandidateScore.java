package com.autoheal.model;

import java.util.List;

public record CandidateScore(
        ElementProfile candidateProfile,
        double totalScore,
        List<AttributeScoreBreakdown> breakdown,
        String proposedStrategy,
        String proposedLocator
) {
}
