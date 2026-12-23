package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.entity.project.ProjectLocation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

public record ProjectLocationsRequest(
        @NotNull @PositiveOrZero Long version,
        @NotNull List<@NotNull @Valid ProjectLocation> locations
) {}
