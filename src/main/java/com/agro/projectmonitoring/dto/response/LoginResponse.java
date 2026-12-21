package com.agro.projectmonitoring.dto.response;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        LoginUserResponse user
) {
}