package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.enums.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.UUID;

public record ProjectOfficersRequest(
        @NotNull @PositiveOrZero Long version,
        @NotNull @Size(max = 4) List<@Valid @NotNull Assignment> officers
) {
    public record Assignment(@NotNull Role role, @NotNull UUID officerId) {}
}
