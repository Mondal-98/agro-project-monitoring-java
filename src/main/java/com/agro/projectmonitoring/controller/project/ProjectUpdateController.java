package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.request.project.*;
import com.agro.projectmonitoring.dto.request.project.ProjectUpdateRequest.*;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.service.ProjectUpdateAudit;
import com.agro.projectmonitoring.service.ProjectUpdateService;
import com.agro.projectmonitoring.service.ProjectUpdateService.Options;
import com.agro.projectmonitoring.service.ProjectUpdateService.State;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project-updates/{id}")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN', 'PROJECT_HEAD', 'EE', 'AE', 'JE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "13. Submitted project updates")
public class ProjectUpdateController {
    private final ProjectUpdateService service;

    @GetMapping("/options")
    @Operation(summary = "Get project-specific edit permissions and dropdowns")
    public ApiSuccessResponse<Options> options(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                              HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Edit options", service.options(jwt, id), request.getRequestURI());
    }

    @PutMapping("/basic-info")
    @Operation(summary = "Update project basic info")
    public ApiSuccessResponse<ProjectDraftResponse> basicInfo(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectBasicInfoRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project updated", service.basicInfo(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/locations")
    @Operation(summary = "Update project locations")
    public ApiSuccessResponse<ProjectDraftResponse> locations(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectLocationsRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project updated", service.locations(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/financial")
    @Operation(summary = "Update project financial")
    public ApiSuccessResponse<ProjectDraftResponse> financial(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectFinancialRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project updated", service.financial(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/timeline")
    @Operation(summary = "Update project timeline")
    public ApiSuccessResponse<ProjectDraftResponse> timeline(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectTimelineRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project updated", service.timeline(jwt, id, body), request.getRequestURI());
    }

    @PutMapping("/officers")
    @Operation(summary = "Update project officers")
    public ApiSuccessResponse<ProjectDraftResponse> officers(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectOfficersRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project updated", service.officers(jwt, id, body), request.getRequestURI());
    }

    @PostMapping("/progress")
    @Operation(summary = "Record physical progress, notes or requirements")
    public ApiSuccessResponse<ProjectDraftResponse> progress(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody Progress body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Progress recorded", service.progress(jwt, id, body), request.getRequestURI());
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload documents or field images with JSON metadata")
    public ApiSuccessResponse<ProjectDraftResponse> upload(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestPart("metadata") ProjectDocumentRequest metadata,
            @RequestPart("files") List<MultipartFile> files, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Documents uploaded", service.upload(jwt, id, metadata, files),
                request.getRequestURI());
    }

    @DeleteMapping("/documents/{documentId}")
    @Operation(summary = "Remove a submitted project document")
    public ApiSuccessResponse<ProjectDraftResponse> remove(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID documentId,
            @RequestParam Long version, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document removed", service.remove(jwt, id, documentId, version),
                request.getRequestURI());
    }

    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
    @Operation(summary = "Inspect project updates newest first, before a given audit ID")
    public ApiSuccessResponse<List<ProjectUpdateAudit.Entry>> history(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(defaultValue = "9223372036854775807") long beforeId,
            @RequestParam(defaultValue = "10") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Update history", service.history(jwt, id, beforeId, size),
                request.getRequestURI());
    }

    @GetMapping("/activity")
    @Operation(summary = "Get progress notes, requirements and extension history")
    public ApiSuccessResponse<State> activity(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                             HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project activity", service.activity(jwt, id), request.getRequestURI());
    }

    @PostMapping("/extensions")
    @Operation(summary = "Request a later expected completion date")
    public ApiSuccessResponse<State> requestExtension(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody Extension body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Extension requested", service.request(jwt, id, body), request.getRequestURI());
    }

    @PostMapping("/extensions/{requestId}/review")
    @Operation(summary = "Forward, approve or reject at the current review stage")
    public ApiSuccessResponse<State> review(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID requestId,
            @Valid @RequestBody Review body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Decision recorded", service.review(jwt, id, requestId, body),
                request.getRequestURI());
    }

    @PostMapping("/extensions/{requestId}/acknowledge")
    @Operation(summary = "Acknowledge a decision and return it to the previous officer level")
    public ApiSuccessResponse<State> acknowledge(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID requestId,
            @RequestParam Long version, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Decision acknowledged", service.acknowledge(jwt, id, requestId, version),
                request.getRequestURI());
    }
}
