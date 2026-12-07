package com.autoheal.model;

public record RunRequest(
        String suite,
        String appVersion,
        String browser,
        Boolean healingEnabled,
        Boolean headless
) {
}
