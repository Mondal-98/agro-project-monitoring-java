package com.agro.projectmonitoring.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Standard successful API response")
public record ApiSuccessResponse<T>(

        @Schema(example = "true")
        boolean success,

        @Schema(example = "200")
        int status,

        @Schema(example = "Request completed successfully")
        String message,

        T data,

        @Schema(example = "2026-12-04T10:30:00Z")
        Instant timestamp,

        @Schema(example = "/api/v1/users/register")
        String path
) {

    public static <T> ApiSuccessResponse<T> of(
            int status,
            String message,
            T data,
            String path
    ) {
        return new ApiSuccessResponse<>(
                true,
                status,
                message,
                data,
                Instant.now(),
                path
        );
    }

    public static ApiSuccessResponse<Void> withoutData(
            int status,
            String message,
            String path
    ) {
        return new ApiSuccessResponse<>(
                true,
                status,
                message,
                null,
                Instant.now(),
                path
        );
    }
}