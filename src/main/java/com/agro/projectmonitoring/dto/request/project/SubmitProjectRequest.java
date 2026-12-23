package com.agro.projectmonitoring.dto.request.project;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record SubmitProjectRequest(@NotNull @PositiveOrZero Long version) {}
