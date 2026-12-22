package com.agro.projectmonitoring.dto.response.master;

import java.time.Instant;
import java.util.UUID;

public record OrderingAuthorityResponse(
        UUID id, String code, String name, String description, boolean active,
        UUID createdBy, UUID updatedBy, Instant createdAt, Instant updatedAt, Long version
) {}
