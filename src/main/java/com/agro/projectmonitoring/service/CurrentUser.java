package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.repository.UserRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.util.UUID;

final class CurrentUser {
    private CurrentUser() {}

    static User requireActive(Jwt jwt, UserRepository userRepository) {
        UUID userId = authenticatedUserId(jwt);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenOperationException("User account is not active");
        }

        return user;
    }

    private static UUID authenticatedUserId(Jwt jwt) {
        if (jwt != null && jwt.getClaims().get("userId") instanceof String value) {
            try {
                UUID id = UUID.fromString(value);
                if (id.toString().equalsIgnoreCase(value)) {
                    return id;
                }
            } catch (IllegalArgumentException ignored) {
                // Treat malformed and missing claims as the same authentication failure.
            }
        }
        throw new InvalidBearerTokenException("Invalid user identity");
    }
}

