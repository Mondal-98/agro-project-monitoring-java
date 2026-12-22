package com.agro.projectmonitoring.controller.master;

import com.agro.projectmonitoring.dto.request.master.ProjectTypeRequest;
import com.agro.projectmonitoring.dto.request.master.MasterStatusRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.master.ProjectTypeResponse;
import com.agro.projectmonitoring.service.master.ProjectTypeService;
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
@RequestMapping("/api/v1/project-types")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "02. Project Type Management", description = "Manage project types")
public class ProjectTypeController {
    private final ProjectTypeService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a project type")
    public ApiSuccessResponse<ProjectTypeResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProjectTypeRequest body,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(201, "Project type created", service.create(jwt, body), request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "Search project types by code, name and active status")
    public ApiSuccessResponse<Page<ProjectTypeResponse>> list(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project types retrieved",
                service.list(jwt, search, active, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a project type")
    public ApiSuccessResponse<ProjectTypeResponse> get(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project type retrieved", service.get(jwt, id), request.getRequestURI());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update project type details")
    public ApiSuccessResponse<ProjectTypeResponse> update(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ProjectTypeRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project type updated", service.update(jwt, id, body), request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a project type")
    public ApiSuccessResponse<ProjectTypeResponse> changeStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MasterStatusRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project type status updated",
                service.changeStatus(jwt, id, body.active()), request.getRequestURI());
    }
}
