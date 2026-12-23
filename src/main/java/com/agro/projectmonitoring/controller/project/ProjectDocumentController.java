package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.request.project.ProjectDocumentRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.entity.project.ProjectDocument;
import com.agro.projectmonitoring.service.ProjectDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project-documents/{id}")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN', 'PROJECT_HEAD', 'EE', 'AE', 'JE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "11. Project Documents")
public class ProjectDocumentController {
    private final ProjectDocumentService service;

    @PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload files with shared JSON metadata to a draft")
    public ApiSuccessResponse<ProjectDraftResponse> upload(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestPart("metadata") ProjectDocumentRequest metadata,
            @RequestPart("files") List<MultipartFile> files, HttpServletRequest request) {
        return ApiSuccessResponse.of(201, "Documents uploaded", service.upload(jwt, id, metadata, files),
                request.getRequestURI());
    }

    @GetMapping
    @Operation(summary = "List accessible project documents")
    public ApiSuccessResponse<List<ProjectDocument>> list(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Documents fetched", service.list(jwt, id), request.getRequestURI());
    }

    @GetMapping("/{documentId}")
    @Operation(summary = "Get document details")
    public ApiSuccessResponse<ProjectDocument> details(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID documentId,
            HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document fetched", service.details(jwt, id, documentId),
                request.getRequestURI());
    }

    @GetMapping("/{documentId}/download")
    @Operation(summary = "Download a document or preview a PDF or image")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID documentId,
            @RequestParam(defaultValue = "false") boolean preview) {
        var result = service.download(jwt, id, documentId);
        var doc = result.document();
        boolean inline = preview && (doc.mediaType().startsWith("image/") || doc.mediaType().equals("application/pdf"));
        var disposition = inline ? ContentDisposition.inline() : ContentDisposition.attachment();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(doc.mediaType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition.filename(doc.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(result.content());
    }

    @PreAuthorize("hasAnyRole('CMD', 'DEVELOPER_ADMIN')")
    @DeleteMapping("/{documentId}")
    @Operation(summary = "Remove a document using the current draft version")
    public ApiSuccessResponse<ProjectDraftResponse> remove(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID documentId,
            @RequestParam Long version, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Document removed", service.remove(jwt, id, documentId, version),
                request.getRequestURI());
    }
}
