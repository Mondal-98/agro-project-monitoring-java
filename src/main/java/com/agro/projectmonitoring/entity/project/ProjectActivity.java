package com.agro.projectmonitoring.entity.project;

import com.agro.projectmonitoring.enums.Role;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Embeddable
public record ProjectActivity(
        @Enumerated(EnumType.STRING) @Column(name = "action_type", length = 30, nullable = false) Action action,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "actor_id", length = 36, nullable = false) UUID actorId,
        @Enumerated(EnumType.STRING) @Column(name = "actor_role", length = 20, nullable = false) Role actorRole,
        @Column(name = "occurred_at", nullable = false) Instant occurredAt,
        @Column(length = 2000) String note,
        @Column(name = "requirement_text", length = 2000) String requirement,
        @Column(name = "physical_progress", precision = 5, scale = 2) BigDecimal physicalProgress,
        @Column(name = "progress_date") LocalDate progressDate,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "request_id", length = 36) UUID requestId,
        @Column(name = "original_date") LocalDate originalDate,
        @Column(name = "requested_date") LocalDate requestedDate,
        @Enumerated(EnumType.STRING) @Column(name = "next_role", length = 20) Role nextRole
) {
    public enum Action { PROGRESS, REQUESTED, FORWARDED, APPROVED, REJECTED, ACKNOWLEDGED, SUPERSEDED }
}
