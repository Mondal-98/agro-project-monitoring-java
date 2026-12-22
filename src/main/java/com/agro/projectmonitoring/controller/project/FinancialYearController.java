package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.FinancialYearResponse;
import com.agro.projectmonitoring.service.FinancialYearService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/financial-years")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "07. Financial Year", description = "Financial years for project creation")
public class FinancialYearController {
    private final FinancialYearService service;

    @GetMapping
    @Operation(summary = "List financial years and identify the current year")
    public ApiSuccessResponse<FinancialYearResponse> list(
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Financial years retrieved", service.list(jwt), request.getRequestURI());
    }
}
