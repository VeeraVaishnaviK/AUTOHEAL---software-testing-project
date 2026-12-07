package com.autoheal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AutoHealProperties properties;

    public WebMvcConfig(AutoHealProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173", "http://127.0.0.1:5173", "http://localhost:3000")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path sampleApp = properties.resolveSampleAppPath();
        Path dataDir = properties.resolveDataPath();

        registry.addResourceHandler("/sample-app/original/**")
                .addResourceLocations(sampleApp.resolve("original-version").toUri().toString());
        registry.addResourceHandler("/sample-app/modified/**")
                .addResourceLocations(sampleApp.resolve("modified-version").toUri().toString());
        registry.addResourceHandler("/files/screenshots/**")
                .addResourceLocations(dataDir.resolve("screenshots").toUri().toString());
        registry.addResourceHandler("/files/reports/**")
                .addResourceLocations(dataDir.resolve("reports").toUri().toString());
        registry.addResourceHandler("/files/dom-snapshots/**")
                .addResourceLocations(dataDir.resolve("dom-snapshots").toUri().toString());
    }
}
