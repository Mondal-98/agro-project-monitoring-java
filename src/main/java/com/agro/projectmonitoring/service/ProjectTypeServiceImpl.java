package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.ProjectTypeRequest;
import com.agro.projectmonitoring.dto.response.master.ProjectTypeResponse;
import com.agro.projectmonitoring.entity.master.ProjectType;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.master.ProjectTypeMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.ProjectTypeRepository;
import com.agro.projectmonitoring.service.master.ProjectTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectTypeServiceImpl implements ProjectTypeService {
    private final ProjectTypeRepository projectTypes;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage project types");
        }
        return user.getId();
    }

    private ProjectType find(UUID id) {
        return projectTypes.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project type not found"));
    }

    @Override
    @Transactional
    public ProjectTypeResponse create(Jwt jwt, ProjectTypeRequest request) {
        UUID actor = requireAdmin(jwt);
        var projectType = new ProjectType(request.code(), request.name(), request.description(), actor);
        if (projectTypes.existsByCodeIgnoreCaseOrNameIgnoreCase(projectType.getCode(), projectType.getName())) {
            throw new DuplicateResourceException("Project type code or name already exists");
        }
        return ProjectTypeMapper.toResponse(projectTypes.saveAndFlush(projectType));
    }

    @Override
    public Page<ProjectTypeResponse> list(Jwt jwt, String search, Boolean active, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return projectTypes.search(search.strip(), active, pageable).map(ProjectTypeMapper::toResponse);
    }

    @Override
    public ProjectTypeResponse get(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return ProjectTypeMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public ProjectTypeResponse update(Jwt jwt, UUID id, ProjectTypeRequest request) {
        UUID actor = requireAdmin(jwt);
        ProjectType projectType = find(id);
        if (projectTypes.existsByCodeIgnoreCaseAndIdNot(request.code(), id)
                || projectTypes.existsByNameIgnoreCaseAndIdNot(request.name().strip(), id)) {
            throw new DuplicateResourceException("Project type code or name already exists");
        }
        projectType.update(request.code(), request.name(), request.description(), actor);
        return ProjectTypeMapper.toResponse(projectTypes.saveAndFlush(projectType));
    }

    @Override
    @Transactional
    public ProjectTypeResponse changeStatus(Jwt jwt, UUID id, boolean active) {
        UUID actor = requireAdmin(jwt);
        ProjectType projectType = find(id);
        projectType.changeStatus(active, actor);
        return ProjectTypeMapper.toResponse(projectTypes.saveAndFlush(projectType));
    }
}
