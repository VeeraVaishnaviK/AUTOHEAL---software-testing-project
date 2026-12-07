package com.autoheal.controller;

import com.autoheal.model.AutoHealSettings;
import com.autoheal.service.SettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public AutoHealSettings getSettings() {
        return settingsService.getSettings();
    }

    @PutMapping
    public AutoHealSettings updateSettings(@RequestBody AutoHealSettings settings) {
        return settingsService.updateSettings(settings);
    }
}
