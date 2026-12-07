package com.autoheal.service;

import com.autoheal.config.AutoHealProperties;
import com.autoheal.model.AutoHealSettings;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Service
public class SettingsService {

    private static final Logger log = LoggerFactory.getLogger(SettingsService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final Path settingsFile;
    private AutoHealSettings cached;

    public SettingsService() {
        this(AutoHealProperties.resolveDirectory("", "data").resolve("settings.json"));
    }

    public SettingsService(Path settingsFile) {
        this.settingsFile = settingsFile;
    }

    public synchronized AutoHealSettings getSettings() {
        if (cached != null) {
            return cached;
        }
        if (Files.exists(settingsFile)) {
            try {
                cached = MAPPER.readValue(settingsFile.toFile(), AutoHealSettings.class);
                return cached;
            } catch (IOException e) {
                log.warn("Failed to read settings from {}, using defaults: {}", settingsFile, e.getMessage());
            }
        }
        cached = AutoHealSettings.defaults();
        return cached;
    }

    public synchronized AutoHealSettings updateSettings(AutoHealSettings updated) {
        int cappedRetries = Math.min(Math.max(updated.maxRetries(), 0), 1);
        AutoHealSettings normalized = new AutoHealSettings(
                updated.healingEnabled(),
                updated.autoHealThreshold(),
                updated.manualApprovalThreshold(),
                updated.ambiguityMargin(),
                cappedRetries,
                updated.manualApprovalEnabled(),
                updated.browser() == null || updated.browser().isBlank() ? "chrome" : updated.browser(),
                updated.headless(),
                updated.weights() == null || updated.weights().isEmpty()
                        ? AutoHealSettings.defaults().weights()
                        : updated.weights()
        );
        this.cached = normalized;
        persist(normalized);
        return normalized;
    }

    private void persist(AutoHealSettings settings) {
        try {
            Files.createDirectories(settingsFile.getParent());
            Path tmp = settingsFile.resolveSibling(settingsFile.getFileName() + ".tmp");
            MAPPER.writeValue(tmp.toFile(), settings);
            try {
                Files.move(tmp, settingsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicEx) {
                Files.move(tmp, settingsFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.warn("Failed to persist settings to {}: {}", settingsFile, e.getMessage());
        }
    }
}
