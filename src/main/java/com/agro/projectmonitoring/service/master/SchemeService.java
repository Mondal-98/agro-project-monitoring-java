package com.agro.projectmonitoring.service.master;

import com.agro.projectmonitoring.dto.request.master.SchemeRequest;
import com.agro.projectmonitoring.dto.response.master.SchemeResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface SchemeService {
    SchemeResponse create(Jwt jwt, SchemeRequest request);
    Page<SchemeResponse> list(Jwt jwt, String search, Boolean active, int page, int size);
    SchemeResponse get(Jwt jwt, UUID id);
    SchemeResponse update(Jwt jwt, UUID id, SchemeRequest request);
    SchemeResponse changeStatus(Jwt jwt, UUID id, boolean active);
}
