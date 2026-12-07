package com.autoheal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
@ConfigurationProperties(prefix = "autoheal")
public class AutoHealProperties {

    private String dataDir = "";
    private String sampleAppDir = "";

    public String getDataDir() {
        return dataDir;
    }

    public void setDataDir(String dataDir) {
        this.dataDir = dataDir;
    }

    public String getSampleAppDir() {
        return sampleAppDir;
    }

    public void setSampleAppDir(String sampleAppDir) {
        this.sampleAppDir = sampleAppDir;
    }

    public Path resolveDataPath() {
        return resolveDirectory(dataDir, "data");
    }

    public Path resolveSampleAppPath() {
        return resolveDirectory(sampleAppDir, "sample-app");
    }

    public static Path resolveDirectory(String configured, String defaultFolderName) {
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured).toAbsolutePath().normalize();
        }
        Path direct = Paths.get(defaultFolderName).toAbsolutePath().normalize();
        if (Files.exists(direct)) {
            return direct;
        }
        Path parent = Paths.get("..", defaultFolderName).toAbsolutePath().normalize();
        if (Files.exists(parent)) {
            return parent;
        }
        return parent;
    }
}
