package com.agro.projectmonitoring.dto.response;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(description = "Standard API error response")
public record ApiErrorResponse(

        @Schema(example = "false")
        boolean success,

        @Schema(example = "400")
        int status,

        @Schema(example = "Bad Request")
        String error,

        @Schema(example = "Request validation failed")
        String message,

        @Schema(example = "/api/v1/users/register")
        String path,

        @Schema(
                description = "Field validation errors",
                nullable = true
        )
        Map<String, String> validationErrors,

        @Schema(example = "2026-12-04T10:30:00Z")
        Instant timestamp
) {
}