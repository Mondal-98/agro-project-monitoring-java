package com.agro.projectmonitoring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("msg91")
public record Msg91Properties(String authKey, String templateId) {
    @Override
    public String toString() {
        return "Msg91Properties[redacted]";
    }
}
