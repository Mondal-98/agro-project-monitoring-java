package com.agro.projectmonitoring.service.master;

import com.agro.projectmonitoring.dto.request.master.ExecutingAgencyRequest;
import com.agro.projectmonitoring.dto.response.master.ExecutingAgencyResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface ExecutingAgencyService {
    ExecutingAgencyResponse create(Jwt jwt, ExecutingAgencyRequest request);
    Page<ExecutingAgencyResponse> list(Jwt jwt, String search, Boolean active, int page, int size);
    ExecutingAgencyResponse get(Jwt jwt, UUID id);
    ExecutingAgencyResponse update(Jwt jwt, UUID id, ExecutingAgencyRequest request);
    ExecutingAgencyResponse changeStatus(Jwt jwt, UUID id, boolean active);
}
