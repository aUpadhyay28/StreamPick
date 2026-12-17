package com.streampick.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.seed")
public record SeedProperties(boolean enabled, String adminEmail, String adminPassword) {
}
