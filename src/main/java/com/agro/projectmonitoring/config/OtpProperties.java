package com.agro.projectmonitoring.config;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.otp")
public record OtpProperties(
        String staticValue,
        long expiryMinutes,
        long resendSeconds,
        int maxAttempts,
        String hashSecret
) {
}