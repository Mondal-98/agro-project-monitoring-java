package com.agro.projectmonitoring.entity.project;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Embeddable
public record ProjectDocument(
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "document_id", length = 36, nullable = false) UUID id,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "document_type_id", length = 36, nullable = false) UUID documentTypeId,
        @Column(nullable = false) String title,
        @Column(length = 150) String memo,
        @Column(name = "document_date") LocalDate documentDate,
        @Column(name = "sanction_order", nullable = false) boolean sanctionOrder,
        @Column(name = "file_name", nullable = false) String fileName,
        @Column(name = "media_type", length = 150, nullable = false) String mediaType,
        @Column(name = "size_bytes", nullable = false) long sizeBytes,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(name = "uploaded_by", length = 36, nullable = false) UUID uploadedBy,
        @Column(name = "uploaded_at", nullable = false) Instant uploadedAt
) {}
