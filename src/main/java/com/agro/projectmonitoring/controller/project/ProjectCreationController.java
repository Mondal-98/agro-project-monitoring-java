package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.request.project.ProjectBasicInfoRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectFinancialRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectLocationsRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectOfficersRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectTimelineRequest;
import com.agro.projectmonitoring.dto.request.project.SubmitProjectRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectReviewResponse;
import com.agro.projectmonitoring.service.ProjectCreationService;
import com.agro.projectmonitoring.service.ProjectSubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project-creation")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "10. Project Creation", description = "Complete draft projects before submission")
public class ProjectCreationController {
    private final ProjectCreationService service;
    private final ProjectSubmissionService submission;

    @GetMapping("/{id}/review")
    @Operation(summary = "Review all draft sections and outstanding validation errors")
    public ApiSuccessResponse<ProjectReviewResponse> review(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project reviewed", submission.review(jwt, id), request.getRequestURI());
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Validate and submit the current draft version")
    public ApiSuccessResponse<ProjectDraftResponse> submit(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody SubmitProjectRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project submitted", submission.submit(jwt, id, body.version()),
                request.getRequestURI());
    }

    @PutMapping("/{id}/officers")
    @Operation(summary = "Replace all draft officers, one per role. Send an empty list to clear")
    public ApiSuccessResponse<ProjectDraftResponse> saveOfficers(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectOfficersRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project officers saved",
                service.saveOfficers(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/{id}/timeline")
    @Operation(summary = "Save draft timeline and progress. Omit unchanged fields and send null to clear")
    public ApiSuccessResponse<ProjectDraftResponse> saveTimeline(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectTimelineRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project timeline saved",
                service.saveTimeline(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/{id}/financial")
    @Operation(summary = "Save draft financial fields. Omit unchanged fields and send null to clear")
    public ApiSuccessResponse<ProjectDraftResponse> saveFinancial(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectFinancialRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Financial information saved",
                service.saveFinancial(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/{id}/locations")
    @Operation(summary = "Replace draft locations in order, or send an empty list to clear them")
    public ApiSuccessResponse<ProjectDraftResponse> saveLocations(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectLocationsRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project locations saved",
                service.saveLocations(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/{id}/basic-info")
    @Operation(summary = "Save basic information using the current draft version")
    public ApiSuccessResponse<ProjectDraftResponse> saveBasicInfo(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectBasicInfoRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Basic information saved",
                service.saveBasicInfo(jwt, id, body), request.getRequestURI());
    }
}
