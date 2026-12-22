package com.agro.projectmonitoring.controller.master;

import com.agro.projectmonitoring.dto.request.master.OrderingAuthorityRequest;
import com.agro.projectmonitoring.dto.request.master.MasterStatusRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.master.OrderingAuthorityResponse;
import com.agro.projectmonitoring.service.master.OrderingAuthorityService;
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
@RequestMapping("/api/v1/ordering-authorities")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "04. Ordering Authority Management", description = "Manage ordering authorities")
public class OrderingAuthorityController {
    private final OrderingAuthorityService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an ordering authority")
    public ApiSuccessResponse<OrderingAuthorityResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OrderingAuthorityRequest body,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(201, "Ordering authority created", service.create(jwt, body), request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "Search ordering authorities by code, name and active status")
    public ApiSuccessResponse<Page<OrderingAuthorityResponse>> list(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Ordering authorities retrieved",
                service.list(jwt, search, active, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an ordering authority")
    public ApiSuccessResponse<OrderingAuthorityResponse> get(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Ordering authority retrieved", service.get(jwt, id), request.getRequestURI());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update ordering authority details")
    public ApiSuccessResponse<OrderingAuthorityResponse> update(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody OrderingAuthorityRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Ordering authority updated", service.update(jwt, id, body), request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate an ordering authority")
    public ApiSuccessResponse<OrderingAuthorityResponse> changeStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MasterStatusRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Ordering authority status updated",
                service.changeStatus(jwt, id, body.active()), request.getRequestURI());
    }
}
