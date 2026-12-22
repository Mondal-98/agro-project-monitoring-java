package com.agro.projectmonitoring.service.master;

import com.agro.projectmonitoring.dto.request.master.DivisionRequest;
import com.agro.projectmonitoring.dto.response.master.DivisionResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface DivisionService {
    DivisionResponse create(Jwt jwt, DivisionRequest request);
    Page<DivisionResponse> list(Jwt jwt, String search, Boolean active, int page, int size);
    DivisionResponse get(Jwt jwt, UUID id);
    DivisionResponse update(Jwt jwt, UUID id, DivisionRequest request);
    DivisionResponse changeStatus(Jwt jwt, UUID id, boolean active);
}
