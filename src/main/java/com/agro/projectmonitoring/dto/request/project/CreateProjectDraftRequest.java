package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.enums.ProjectEntryType;
import jakarta.validation.constraints.Size;

public record CreateProjectDraftRequest(
        @Size(max = 255) String projectName,
        ProjectEntryType entryType,
        Boolean csr
) {}
