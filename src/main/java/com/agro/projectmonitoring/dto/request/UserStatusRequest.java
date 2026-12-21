package com.agro.projectmonitoring.dto.request;

import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(@NotNull Boolean active) {}
