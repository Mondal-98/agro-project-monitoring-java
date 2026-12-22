package com.agro.projectmonitoring.controller.master;

import com.agro.projectmonitoring.dto.request.master.DivisionRequest;
import com.agro.projectmonitoring.dto.request.master.MasterStatusRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.master.DivisionResponse;
import com.agro.projectmonitoring.service.master.DivisionService;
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
@RequestMapping("/api/v1/divisions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "01. Division Management", description = "Manage project divisions")
public class DivisionController {
    private final DivisionService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a division")
    public ApiSuccessResponse<DivisionResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DivisionRequest body,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(201, "Division created", service.create(jwt, body), request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "Search divisions by code, name and active status")
    public ApiSuccessResponse<Page<DivisionResponse>> list(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Divisions retrieved",
                service.list(jwt, search, active, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a division")
    public ApiSuccessResponse<DivisionResponse> get(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Division retrieved", service.get(jwt, id), request.getRequestURI());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update division details")
    public ApiSuccessResponse<DivisionResponse> update(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody DivisionRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Division updated", service.update(jwt, id, body), request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a division")
    public ApiSuccessResponse<DivisionResponse> changeStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MasterStatusRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Division status updated",
                service.changeStatus(jwt, id, body.active()), request.getRequestURI());
    }
}
