package com.agro.projectmonitoring.entity.project;

import com.agro.projectmonitoring.enums.Role;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// Each change supersedes the previous entry for this role. Null means removal.
@Embeddable
public record OfficerChange(
        @Enumerated(EnumType.STRING) @Column(name = "officer_role", length = 20, nullable = false) Role role,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "officer_id", length = 36) UUID officerId,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "changed_by", length = 36, nullable = false) UUID changedBy,
        @Column(name = "changed_at", nullable = false) Instant changedAt
) {}
