package com.autoheal.engine;

import com.autoheal.model.AttributeScoreBreakdown;
import com.autoheal.model.AutoHealSettings;
import com.autoheal.model.ElementProfile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Deterministic weighted similarity calculator (0-100) with per-attribute breakdown
 * and neutral exclusion + renormalization for mutually missing attributes.
 */
public class SimilarityCalculator {

    public record ScoreResult(double totalScore, List<AttributeScoreBreakdown> breakdown) {
    }

    public ScoreResult calculate(ElementProfile original, ElementProfile candidate, AutoHealSettings settings) {
        Map<String, Integer> weights = settings != null && settings.weights() != null
                ? settings.weights()
                : AutoHealSettings.defaults().weights();

        List<AttributeEval> evals = List.of(
                evalTokens("id", original.id(), candidate.id(), weights.getOrDefault("id", 20)),
                evalTokens("name", original.name(), candidate.name(), weights.getOrDefault("name", 15)),
                evalExact("tag", original.tag(), candidate.tag(), weights.getOrDefault("tag", 10)),
                evalClassSet("classList", original.classList(), candidate.classList(), weights.getOrDefault("classList", 10)),
                evalNormalizedText("placeholder", original.placeholder(), candidate.placeholder(), weights.getOrDefault("placeholder", 15)),
                evalNormalizedText("text", bestText(original), bestText(candidate), weights.getOrDefault("text", 15)),
                evalNormalizedText("ariaLabel", original.ariaLabel(), candidate.ariaLabel(), weights.getOrDefault("ariaLabel", 10)),
                evalExact("inputType", original.inputType(), candidate.inputType(), weights.getOrDefault("inputType", 5))
        );

        int activeWeightSum = evals.stream()
                .filter(e -> !e.excluded)
                .mapToInt(e -> e.weight)
                .sum();

        if (activeWeightSum <= 0) {
            return new ScoreResult(0.0, List.of());
        }

        double scale = 100.0 / activeWeightSum;
        double total = 0.0;
        List<AttributeScoreBreakdown> breakdown = new ArrayList<>();

        for (AttributeEval e : evals) {
            double maxPoints = e.excluded ? 0.0 : round2(e.weight * scale);
            double weightedScore = e.excluded ? 0.0 : round2(e.similarity * e.weight * scale);
            total += weightedScore;
            breakdown.add(new AttributeScoreBreakdown(
                    e.name,
                    e.origVal,
                    e.candVal,
                    e.weight,
                    round2(e.similarity),
                    weightedScore,
                    maxPoints,
                    e.excluded
            ));
        }

        return new ScoreResult(round2(Math.min(100.0, total)), breakdown);
    }

    private String bestText(ElementProfile p) {
        if (p.visibleText() != null && !p.visibleText().isBlank()) {
            return p.visibleText();
        }
        return p.nearbyLabelText() != null ? p.nearbyLabelText() : "";
    }

    private AttributeEval evalExact(String attr, String a, String b, int weight) {
        String na = normalize(a);
        String nb = normalize(b);
        if (na.isEmpty() && nb.isEmpty()) {
            return new AttributeEval(attr, na, nb, weight, 0.0, true);
        }
        if (na.isEmpty() || nb.isEmpty()) {
            return new AttributeEval(attr, na, nb, weight, 0.0, false);
        }
        double sim = na.equals(nb) ? 1.0 : 0.0;
        return new AttributeEval(attr, na, nb, weight, sim, false);
    }

    private AttributeEval evalTokens(String attr, String a, String b, int weight) {
        String sa = safe(a);
        String sb = safe(b);
        if (sa.isEmpty() && sb.isEmpty()) {
            return new AttributeEval(attr, sa, sb, weight, 0.0, true);
        }
        if (sa.isEmpty() || sb.isEmpty()) {
            return new AttributeEval(attr, sa, sb, weight, 0.0, false);
        }
        if (sa.equalsIgnoreCase(sb)) {
            return new AttributeEval(attr, sa, sb, weight, 1.0, false);
        }
        Set<String> tokensA = tokenizeIdentifier(sa);
        Set<String> tokensB = tokenizeIdentifier(sb);
        double sim = dice(tokensA, tokensB);
        if (sim == 0.0 && hasPrefixMatch(tokensA, tokensB)) {
            return new AttributeEval(attr, sa, sb, weight, 0.5, false);
        }
        return new AttributeEval(attr, sa, sb, weight, sim, false);
    }

    private AttributeEval evalClassSet(String attr, List<String> a, List<String> b, int weight) {
        Set<String> setA = a == null ? Set.of() : a.stream().map(this::normalize).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        Set<String> setB = b == null ? Set.of() : b.stream().map(this::normalize).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        String sa = String.join(" ", setA);
        String sb = String.join(" ", setB);
        if (setA.isEmpty() && setB.isEmpty()) {
            return new AttributeEval(attr, sa, sb, weight, 0.0, true);
        }
        if (setA.isEmpty() || setB.isEmpty()) {
            return new AttributeEval(attr, sa, sb, weight, 0.0, false);
        }
        return new AttributeEval(attr, sa, sb, weight, jaccard(setA, setB), false);
    }

    private AttributeEval evalNormalizedText(String attr, String a, String b, int weight) {
        String na = normalize(a);
        String nb = normalize(b);
        if (na.isEmpty() && nb.isEmpty()) {
            return new AttributeEval(attr, na, nb, weight, 0.0, true);
        }
        if (na.isEmpty() || nb.isEmpty()) {
            return new AttributeEval(attr, na, nb, weight, 0.0, false);
        }
        if (na.equals(nb)) {
            return new AttributeEval(attr, na, nb, weight, 1.0, false);
        }
        Set<String> tA = Arrays.stream(na.split("\\s+")).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        Set<String> tB = Arrays.stream(nb.split("\\s+")).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        double sim = jaccard(tA, tB);
        if (na.contains(nb) || nb.contains(na)) {
            sim = Math.max(sim, 0.75);
        }
        return new AttributeEval(attr, na, nb, weight, sim, false);
    }

    public static Set<String> tokenizeIdentifier(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        // Split camelCase, underscores, hyphens, dots, spaces
        String spaced = raw.replaceAll("([a-z])([A-Z])", "$1 $2")
                .replaceAll("[_\\-.]+", " ")
                .toLowerCase(Locale.ROOT)
                .trim();
        if (spaced.isEmpty()) {
            return Set.of();
        }
        return Arrays.stream(spaced.split("\\s+"))
                .filter(s -> !s.isBlank())
                .collect(Collectors.toSet());
    }

    public static double dice(Set<String> a, Set<String> b) {
        if (a.isEmpty() && b.isEmpty()) return 1.0;
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        return (2.0 * intersection.size()) / (a.size() + b.size());
    }

    public static double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() && b.isEmpty()) return 1.0;
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) intersection.size() / union.size();
    }

    private static boolean hasPrefixMatch(Set<String> a, Set<String> b) {
        for (String ta : a) {
            if (ta.length() < 4) continue;
            for (String tb : b) {
                if (tb.length() < 4) continue;
                if (ta.startsWith(tb) || tb.startsWith(ta)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private record AttributeEval(String name, String origVal, String candVal, int weight, double similarity, boolean excluded) {
    }
}
