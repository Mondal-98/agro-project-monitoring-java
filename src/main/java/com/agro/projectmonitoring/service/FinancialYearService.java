package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.project.FinancialYearResponse;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.stream.IntStream;

@Service
public class FinancialYearService {
    private final UserRepository users;
    private final Clock clock;
    private final int startYear;
    private final int futureYears;

    public FinancialYearService(UserRepository users, @Qualifier("financialYearClock") Clock clock,
            @Value("${project.financial-year.start-year:2000}") int startYear,
            @Value("${project.financial-year.future-years:1}") int futureYears) {
        int current = financialYearStart(LocalDate.now(clock));
        if (startYear < 1000 || startYear > current || futureYears < 0 || futureYears > 9999 - current) {
            throw new IllegalArgumentException("Invalid financial year range");
        }
        this.users = users;
        this.clock = clock;
        this.startYear = startYear;
        this.futureYears = futureYears;
    }

    public FinancialYearResponse list(Jwt jwt) {
        if (!CurrentUser.requireActive(jwt, users).getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can list financial years");
        }
        int current = financialYearStart(LocalDate.now(clock));
        int last = current + futureYears;
        var years = IntStream.iterate(last, year -> year >= startYear, year -> year - 1)
                .mapToObj(FinancialYearService::label)
                .toList();
        return new FinancialYearResponse(label(current), years);
    }

    boolean isSelectable(String year) {
        int current = financialYearStart(LocalDate.now(clock));
        return IntStream.rangeClosed(startYear, current + futureYears)
                .anyMatch(start -> label(start).equals(year));
    }

    private static int financialYearStart(LocalDate date) {
        return date.getMonthValue() < 4 ? date.getYear() - 1 : date.getYear();
    }

    private static String label(int year) {
        return String.format(Locale.ROOT, "%d-%02d", year, (year + 1) % 100);
    }
}
