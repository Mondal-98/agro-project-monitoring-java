package com.agro.projectmonitoring.mapper.project;

import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.entity.project.ProjectDocument;

public final class ProjectDraftMapper {
    private ProjectDraftMapper() {}

    public static ProjectDraftResponse toResponse(Project project) {
        return new ProjectDraftResponse(project.getId(), project.getVersion(), project.getSubmissionStatus(),
                project.getProjectName(), project.getEntryType(), project.isCsr(), project.getProjectCode(),
                project.getLegacyReference(), project.getFinancialYear(), project.getPriority(), project.getDescription(),
                project.getDivisionId(), project.getProjectTypeId(), project.getSchemeId(),
                project.getOrderingAuthorityId(), project.getExecutingAgencyId(),
                project.getLocations(), project.getFinancial(), project.getTimeline(),
                project.getOfficers().entrySet().stream()
                        .map(entry -> new ProjectDraftResponse.Officer(entry.getKey(), entry.getValue())).toList(),
                project.getDocuments(), project.getDocuments().stream().filter(ProjectDocument::sanctionOrder)
                        .map(ProjectDocument::id).findFirst().orElse(null),
                project.getCreatedBy(), project.getUpdatedBy(), project.getCreatedAt(), project.getUpdatedAt());
    }
}
