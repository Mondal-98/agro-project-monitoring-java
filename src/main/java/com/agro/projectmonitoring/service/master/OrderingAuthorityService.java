package com.agro.projectmonitoring.service.master;

import com.agro.projectmonitoring.dto.request.master.OrderingAuthorityRequest;
import com.agro.projectmonitoring.dto.response.master.OrderingAuthorityResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface OrderingAuthorityService {
    OrderingAuthorityResponse create(Jwt jwt, OrderingAuthorityRequest request);
    Page<OrderingAuthorityResponse> list(Jwt jwt, String search, Boolean active, int page, int size);
    OrderingAuthorityResponse get(Jwt jwt, UUID id);
    OrderingAuthorityResponse update(Jwt jwt, UUID id, OrderingAuthorityRequest request);
    OrderingAuthorityResponse changeStatus(Jwt jwt, UUID id, boolean active);
}
