package com.agro.projectmonitoring.service.master;

import com.agro.projectmonitoring.dto.request.master.ProjectTypeRequest;
import com.agro.projectmonitoring.dto.response.master.ProjectTypeResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface ProjectTypeService {
    ProjectTypeResponse create(Jwt jwt, ProjectTypeRequest request);
    Page<ProjectTypeResponse> list(Jwt jwt, String search, Boolean active, int page, int size);
    ProjectTypeResponse get(Jwt jwt, UUID id);
    ProjectTypeResponse update(Jwt jwt, UUID id, ProjectTypeRequest request);
    ProjectTypeResponse changeStatus(Jwt jwt, UUID id, boolean active);
}
