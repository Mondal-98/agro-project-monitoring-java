package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.OfficerOption;
import com.agro.projectmonitoring.dto.response.project.ProjectFormOptionsResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectMetadataResponse;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.service.ProjectFormService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/project-forms")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "08. Project Form Options", description = "Dropdowns for project creation")
public class ProjectFormController {
    private final ProjectFormService service;

    @GetMapping("/officers")
    @Operation(summary = "List active officers by role (PROJECT_HEAD, EE, AE or JE)")
    public ApiSuccessResponse<List<OfficerOption>> officers(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(required = true, schema = @Schema(allowableValues = {"PROJECT_HEAD", "EE", "AE", "JE"}))
            @RequestParam(required = false) Role role,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Officers retrieved", service.officers(jwt, role), request.getRequestURI());
    }

    @GetMapping("/metadata")
    @Operation(summary = "List project entry types, priorities, statuses and reporting frequencies")
    public ApiSuccessResponse<ProjectMetadataResponse> metadata(
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project metadata retrieved", service.metadata(jwt), request.getRequestURI());
    }

    @GetMapping("/options")
    @Operation(summary = "List active master options for project creation")
    public ApiSuccessResponse<ProjectFormOptionsResponse> options(
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project options retrieved", service.options(jwt), request.getRequestURI());
    }
}
