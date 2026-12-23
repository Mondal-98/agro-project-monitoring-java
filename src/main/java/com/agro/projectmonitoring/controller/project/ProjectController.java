package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.request.project.ProjectFilter;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectDetailsResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectListItem;
import com.agro.projectmonitoring.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN', 'PROJECT_HEAD', 'EE', 'AE', 'JE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "12. Projects")
public class ProjectController {
    private final ProjectService service;

    @GetMapping
    @Operation(summary = "Search submitted projects visible to the current user",
            description = "Combine filters with AND. Search matches name, code or legacy reference. "
                    + "Location filters match a single site. Date and amount bounds are inclusive. "
                    + "Sort by updatedAt, createdAt, projectName, projectCode, financialYear, sanctionedAmount, "
                    + "physicalProgress, financialProgress, workOrderStartDate or expectedCompletionDate.")
    public ApiSuccessResponse<Page<ProjectListItem>> list(
            @AuthenticationPrincipal Jwt jwt, @Valid @ParameterObject @ModelAttribute ProjectFilter filter,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Projects fetched", service.list(jwt, filter), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "View a submitted project and its current assignments")
    public ApiSuccessResponse<ProjectDetailsResponse> details(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Project fetched", service.details(jwt, id), request.getRequestURI());
    }
}
