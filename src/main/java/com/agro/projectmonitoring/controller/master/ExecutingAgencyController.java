package com.agro.projectmonitoring.controller.master;

import com.agro.projectmonitoring.dto.request.master.ExecutingAgencyRequest;
import com.agro.projectmonitoring.dto.request.master.MasterStatusRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.master.ExecutingAgencyResponse;
import com.agro.projectmonitoring.service.master.ExecutingAgencyService;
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
@RequestMapping("/api/v1/executing-agencies")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "05. Executing Agency Management", description = "Manage executing agencies")
public class ExecutingAgencyController {
    private final ExecutingAgencyService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an executing agency")
    public ApiSuccessResponse<ExecutingAgencyResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ExecutingAgencyRequest body,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(201, "Executing agency created", service.create(jwt, body), request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "Search executing agencies by code, name and active status")
    public ApiSuccessResponse<Page<ExecutingAgencyResponse>> list(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Executing agencies retrieved",
                service.list(jwt, search, active, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an executing agency")
    public ApiSuccessResponse<ExecutingAgencyResponse> get(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Executing agency retrieved", service.get(jwt, id), request.getRequestURI());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update executing agency details")
    public ApiSuccessResponse<ExecutingAgencyResponse> update(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ExecutingAgencyRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Executing agency updated", service.update(jwt, id, body), request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate an executing agency")
    public ApiSuccessResponse<ExecutingAgencyResponse> changeStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MasterStatusRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Executing agency status updated",
                service.changeStatus(jwt, id, body.active()), request.getRequestURI());
    }
}
