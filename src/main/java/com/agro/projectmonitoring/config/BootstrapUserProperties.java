package com.agro.projectmonitoring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap")
public record BootstrapUserProperties(
        boolean enabled,
        BootstrapUser cmd,
        BootstrapUser developerAdmin
) {

    public record BootstrapUser(
            String name,
            String mobile,
            String employeeCode
    ) {
    }
}