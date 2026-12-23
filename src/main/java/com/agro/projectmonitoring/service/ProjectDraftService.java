package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.CreateProjectDraftRequest;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static com.agro.projectmonitoring.enums.ProjectSubmissionStatus.DRAFT;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectDraftService {
    private final ProjectRepository projects;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var actor = CurrentUser.requireActive(jwt, users);
        if (!actor.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage project drafts");
        }
        return actor.getId();
    }

    @Transactional
    public ProjectDraftResponse create(Jwt jwt, CreateProjectDraftRequest request) {
        UUID actor = requireAdmin(jwt);
        Project draft = Project.draft(request.projectName(), request.entryType(),
                Boolean.TRUE.equals(request.csr()), actor);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    public Page<ProjectDraftResponse> list(Jwt jwt, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt", "id"));
        return projects.findBySubmissionStatus(DRAFT, pageable).map(ProjectDraftMapper::toResponse);
    }

    public ProjectDraftResponse resume(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return projects.findByIdAndSubmissionStatus(id, DRAFT)
                .map(ProjectDraftMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Project draft not found"));
    }

    @Transactional
    public void discard(Jwt jwt, UUID id) {
        UUID actor = requireAdmin(jwt);
        Project draft = projects.findLockedByIdAndSubmissionStatus(id, DRAFT)
                .orElseThrow(() -> new ResourceNotFoundException("Project draft not found"));
        draft.discard(actor);
    }
}
