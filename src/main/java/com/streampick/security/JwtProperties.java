package com.streampick.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param secret base64-encoded HMAC key, at least 256 bits
 * @param ttl how long an issued token stays valid
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration ttl) {
}
