package com.agro.projectmonitoring.controller.master;

import com.agro.projectmonitoring.dto.request.master.DocumentTypeRequest;
import com.agro.projectmonitoring.dto.request.master.MasterStatusRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.master.DocumentTypeResponse;
import com.agro.projectmonitoring.service.master.DocumentTypeService;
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
@RequestMapping("/api/v1/document-types")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "06. Document Type Management", description = "Manage document types")
public class DocumentTypeController {
    private final DocumentTypeService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a document type")
    public ApiSuccessResponse<DocumentTypeResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DocumentTypeRequest body,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(201, "Document type created", service.create(jwt, body), request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "Search document types by code, name and active status")
    public ApiSuccessResponse<Page<DocumentTypeResponse>> list(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document types retrieved",
                service.list(jwt, search, active, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a document type")
    public ApiSuccessResponse<DocumentTypeResponse> get(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document type retrieved", service.get(jwt, id), request.getRequestURI());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update document type details")
    public ApiSuccessResponse<DocumentTypeResponse> update(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody DocumentTypeRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document type updated", service.update(jwt, id, body), request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a document type")
    public ApiSuccessResponse<DocumentTypeResponse> changeStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MasterStatusRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document type status updated",
                service.changeStatus(jwt, id, body.active()), request.getRequestURI());
    }
}
