package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.request.project.CreateProjectDraftRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.service.ProjectDraftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project-drafts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "09. Project Draft Management", description = "Manage unfinished projects before submission")
public class ProjectDraftController {
    private final ProjectDraftService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Start a new or historical project draft")
    public ApiSuccessResponse<ProjectDraftResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody(required = false) CreateProjectDraftRequest body,
            HttpServletRequest request) {
        var input = body == null ? new CreateProjectDraftRequest(null, null, false) : body;
        return ApiSuccessResponse.of(201, "Project draft created", service.create(jwt, input), request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "List drafts by most recent change")
    public ApiSuccessResponse<Page<ProjectDraftResponse>> list(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project drafts retrieved",
                service.list(jwt, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Resume a project draft")
    public ApiSuccessResponse<ProjectDraftResponse> resume(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project draft retrieved", service.resume(jwt, id), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Discard an unfinished project")
    public ApiSuccessResponse<Void> discard(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        service.discard(jwt, id);
        return ApiSuccessResponse.withoutData(200, "Project draft discarded", request.getRequestURI());
    }
}
