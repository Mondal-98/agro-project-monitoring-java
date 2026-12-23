package com.agro.projectmonitoring.dto.request.project;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.UUID;

public record ProjectDocumentRequest(
        @NotNull @PositiveOrZero Long version,
        @NotNull UUID documentTypeId,
        @NotBlank @Size(max = 255) String title,
        @Size(max = 150) String memo,
        LocalDate documentDate,
        boolean sanctionOrder
) {}
