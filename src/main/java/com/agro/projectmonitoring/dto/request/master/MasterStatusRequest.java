package com.agro.projectmonitoring.dto.request.master;

import jakarta.validation.constraints.NotNull;

public record MasterStatusRequest(@NotNull Boolean active) {}
