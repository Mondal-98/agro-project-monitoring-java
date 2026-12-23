package com.agro.projectmonitoring.dto.response.project;

import java.util.Map;

public record ProjectReviewResponse(ProjectDraftResponse project, Map<String, String> validationErrors) {}
