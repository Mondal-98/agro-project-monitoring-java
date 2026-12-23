package com.agro.projectmonitoring.dto.response.project;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.util.List;

public record ProjectDetailsResponse(
        @JsonUnwrapped ProjectDraftResponse project,
        String divisionName, String projectTypeName, String schemeName,
        String orderingAuthorityName, String executingAgencyName,
        List<OfficerOption> officerDetails
) {}
