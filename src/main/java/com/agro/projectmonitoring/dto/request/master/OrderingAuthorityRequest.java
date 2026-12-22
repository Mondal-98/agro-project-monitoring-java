package com.agro.projectmonitoring.dto.request.master;

import jakarta.validation.constraints.*;

public record OrderingAuthorityRequest(
        @NotBlank @Size(max = 20) @Pattern(regexp = "[A-Za-z0-9_-]+") String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description
) {}
