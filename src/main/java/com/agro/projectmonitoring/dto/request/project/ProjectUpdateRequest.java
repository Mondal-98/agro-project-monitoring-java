package com.agro.projectmonitoring.dto.request.project;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class
ProjectUpdateRequest {
    private ProjectUpdateRequest() {}

    public record Progress(
            @NotNull @PositiveOrZero Long version,
            @PositiveOrZero @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal physicalProgress,
            LocalDate progressAsOfDate,
            @Size(max = 2000) String note,
            @Size(max = 2000) String requirement
    ) {
        @com.fasterxml.jackson.annotation.JsonAnySetter
        public void rejectUnsupportedField(String field, Object value) {
            throw new IllegalArgumentException("Unsupported progress field: " + field);
        }
    }

    public record Extension(
            @NotNull @PositiveOrZero Long version,
            @NotNull LocalDate requestedDate,
            @NotBlank @Size(max = 2000) String reason
    ) {}

    public enum Decision { FORWARD, APPROVE, REJECT }

    public record Review(
            @NotNull @PositiveOrZero Long version,
            @NotNull Decision decision,
            @NotBlank @Size(max = 2000) String reason
    ) {}
}
