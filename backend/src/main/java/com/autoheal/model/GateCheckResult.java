package com.autoheal.model;

public record GateCheckResult(
        String gateName,
        boolean passed,
        String detail
) {
}
