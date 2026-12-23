package com.agro.projectmonitoring.service;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashSet;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ProjectCodeGeneratorServiceTest {
    @Test
    void concurrentNumbersAreUniquePerYearAndRollbackRestoresSequence() throws Exception {
        var source = new DriverManagerDataSource("jdbc:h2:mem:codes;MODE=MySQL;DB_CLOSE_DELAY=-1");
        var jdbc = new JdbcTemplate(source);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        var codes = new ProjectCodeGenerator(jdbc);
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V16__create_project_code_sequences.sql"))
                .execute(source);
        try (var pool = Executors.newFixedThreadPool(4)) {
            tx.executeWithoutResult(status -> {
                assertEquals("WBAIC-PRJ-2023-0001", codes.next("2023-24"));
                status.setRollbackOnly();
            });
            var tasks = IntStream.range(0, 12).<Callable<String>>mapToObj(i ->
                    () -> tx.execute(status -> codes.next("2023-24"))).toList();
            var results = new HashSet<String>();
            for (var result : pool.invokeAll(tasks)) results.add(result.get());
            assertEquals(12, results.size());
            assertTrue(results.contains("WBAIC-PRJ-2023-0001"));
            assertTrue(results.contains("WBAIC-PRJ-2023-0012"));
            assertEquals("WBAIC-PRJ-2024-0001", tx.execute(status -> codes.next("2024-25")));
        } finally {
            jdbc.execute("shutdown");
        }
    }
}
