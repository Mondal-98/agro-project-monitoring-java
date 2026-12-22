package com.agro.projectmonitoring.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration(proxyBeanMethods = false)
public class FinancialYearConfig {
    @Bean
    public Clock financialYearClock() {
        return Clock.system(ZoneId.of("Asia/Kolkata"));
    }
}
