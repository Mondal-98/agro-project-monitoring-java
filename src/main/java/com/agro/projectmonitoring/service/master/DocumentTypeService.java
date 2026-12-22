package com.agro.projectmonitoring.service.master;

import com.agro.projectmonitoring.dto.request.master.DocumentTypeRequest;
import com.agro.projectmonitoring.dto.response.master.DocumentTypeResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface DocumentTypeService {
    DocumentTypeResponse create(Jwt jwt, DocumentTypeRequest request);
    Page<DocumentTypeResponse> list(Jwt jwt, String search, Boolean active, int page, int size);
    DocumentTypeResponse get(Jwt jwt, UUID id);
    DocumentTypeResponse update(Jwt jwt, UUID id, DocumentTypeRequest request);
    DocumentTypeResponse changeStatus(Jwt jwt, UUID id, boolean active);
}
