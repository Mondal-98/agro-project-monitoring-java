package com.agro.projectmonitoring.dto.response.project;

import com.agro.projectmonitoring.enums.ProjectEntryType;
import com.agro.projectmonitoring.enums.ProjectPriority;
import com.agro.projectmonitoring.enums.ProjectStatus;
import com.agro.projectmonitoring.enums.ReportingFrequency;

import java.util.List;

public record ProjectMetadataResponse(
        List<ProjectEntryType> projectEntryTypes,
        List<ProjectPriority> priorities,
        List<ProjectStatus> projectStatuses,
        List<ReportingFrequency> reportingFrequencies
) {
    public static ProjectMetadataResponse fromEnums() {
        return new ProjectMetadataResponse(List.of(ProjectEntryType.values()), List.of(ProjectPriority.values()),
                List.of(ProjectStatus.values()), List.of(ReportingFrequency.values()));
    }
}
