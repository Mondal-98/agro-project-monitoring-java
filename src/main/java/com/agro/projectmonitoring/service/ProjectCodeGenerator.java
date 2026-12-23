package com.agro.projectmonitoring.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@RequiredArgsConstructor
public class ProjectCodeGenerator {
    private final JdbcTemplate jdbc;

    @Transactional(propagation = Propagation.MANDATORY)
    public String next(String financialYear) {
        int year = Integer.parseInt(financialYear.substring(0, 4));
        // The upsert locks this year's row until the project transaction ends.
        jdbc.update("""
                INSERT INTO project_code_sequences (start_year, last_number) VALUES (?, 1)
                ON DUPLICATE KEY UPDATE last_number = last_number + 1
                """, year);
        Long number = jdbc.queryForObject(
                "SELECT last_number FROM project_code_sequences WHERE start_year = ? FOR UPDATE",
                Long.class, year);
        return String.format(Locale.ROOT, "WBAIC-PRJ-%04d-%04d", year, number);
    }
}
