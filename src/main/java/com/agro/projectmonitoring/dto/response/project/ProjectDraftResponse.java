package com.agro.projectmonitoring.dto.response.project;

import com.agro.projectmonitoring.entity.project.ProjectDocument;
import com.agro.projectmonitoring.entity.project.ProjectFinancial;
import com.agro.projectmonitoring.entity.project.ProjectLocation;
import com.agro.projectmonitoring.entity.project.ProjectTimeline;
import com.agro.projectmonitoring.enums.ProjectEntryType;
import com.agro.projectmonitoring.enums.ProjectPriority;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import com.agro.projectmonitoring.enums.Role;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProjectDraftResponse(
        UUID id, Long version, ProjectSubmissionStatus submissionStatus,
        String projectName, ProjectEntryType entryType, boolean csr, String projectCode,
        String legacyReference, String financialYear, ProjectPriority priority, String description,
        UUID divisionId, UUID projectTypeId, UUID schemeId, UUID orderingAuthorityId, UUID executingAgencyId,
        List<ProjectLocation> locations, ProjectFinancial financial, ProjectTimeline timeline,
        List<Officer> officers, List<ProjectDocument> documents, UUID sanctionDocumentId,
        UUID createdBy, UUID updatedBy, Instant createdAt, Instant updatedAt
) {
    public record Officer(Role role, UUID officerId) {}
}
