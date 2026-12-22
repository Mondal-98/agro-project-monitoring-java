package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.config.FinancialYearConfig;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinancialYearServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final User actor = mock(User.class);
    private final UUID id = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256")
            .claim("userId", id.toString()).build();
    private final Clock april = Clock.fixed(Instant.parse("2026-03-31T18:30:00Z"),
            new FinancialYearConfig().financialYearClock().getZone());

    FinancialYearServiceTest() {
        when(users.findById(id)).thenReturn(Optional.of(actor));
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(actor.getRole()).thenReturn(Role.CMD);
    }

    @Test
    void rollsOverAtIndianMidnight() {
        Clock march = Clock.fixed(april.instant().minusSeconds(1), april.getZone());
        var before = new FinancialYearService(users, march, 2024, 0).list(jwt);
        assertEquals("2025-26", before.currentFinancialYear());
        assertEquals(List.of("2025-26", "2024-25"), before.financialYears());
        var after = new FinancialYearService(users, april, 2000, 1).list(jwt);
        assertEquals("2026-27", after.currentFinancialYear());
        assertEquals("2027-28", after.financialYears().getFirst());
        assertEquals("2000-01", after.financialYears().getLast());
        assertEquals(28, after.financialYears().size());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void restrictsAccess(Role role) {
        when(actor.getRole()).thenReturn(role);
        var service = new FinancialYearService(users, april, 2026, 0);
        if (role == Role.CMD || role == Role.DEVELOPER_ADMIN) {
            assertEquals(List.of("2026-27"), service.list(jwt).financialYears());
        } else {
            assertThrows(ForbiddenOperationException.class, () -> service.list(jwt));
        }
    }

    @Test
    void rejectsInvalidRange() {
        assertThrows(IllegalArgumentException.class, () -> new FinancialYearService(users, april, 2027, 1));
        assertThrows(IllegalArgumentException.class, () -> new FinancialYearService(users, april, 2000, -1));
    }
}
