package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectReviewResponse;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import com.agro.projectmonitoring.exception.ProjectSubmissionException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectSubmissionService {
    private final ProjectCreationService creation;
    private final ProjectRepository projects;
    private final ProjectSubmissionValidator validator;
    private final ProjectCodeGenerator codes;

    @Transactional(readOnly = true)
    public ProjectReviewResponse review(Jwt jwt, UUID id) {
        creation.requireAdmin(jwt);
        var draft = projects.findByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT)
                .orElseThrow(() -> new ResourceNotFoundException("Project draft not found"));
        return new ProjectReviewResponse(ProjectDraftMapper.toResponse(draft), validator.validate(draft));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProjectDraftResponse submit(Jwt jwt, UUID id, Long version) {
        UUID actor = creation.requireAdmin(jwt);
        var draft = creation.lockedDraft(id, version);
        var errors = validator.validate(draft);
        if (!errors.isEmpty()) {
            throw new ProjectSubmissionException(errors);
        }
        draft.submit(codes.next(draft.getFinancialYear()), actor);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }
}
