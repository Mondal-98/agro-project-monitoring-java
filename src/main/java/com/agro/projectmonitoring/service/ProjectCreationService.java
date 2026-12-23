package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.ProjectBasicInfoRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectFinancialRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectLocationsRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectOfficersRequest;
import com.agro.projectmonitoring.dto.request.project.ProjectTimelineRequest;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.*;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ProjectCreationService {
    private final ProjectRepository projects;
    private final UserRepository users;
    private final FinancialYearService years;
    private final DivisionRepository divisionRepository;
    private final SchemeRepository schemeRepository;
    private final OrderingAuthorityRepository orderingAuthorityRepository;
    private final ExecutingAgencyRepository executingAgencyRepository;

    User requireActive(Jwt jwt) {
        return CurrentUser.requireActive(jwt, users);
    }

    UUID requireAdmin(Jwt jwt) {
        var actor = requireActive(jwt);
        if (!actor.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can edit drafts");
        }
        return actor.getId();
    }

    Project lockedDraft(UUID id, Long version) {
        Project draft = projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT)
                .orElseThrow(() -> new ResourceNotFoundException("Project draft not found"));
        if (!version.equals(draft.getVersion())) {
            throw new OptimisticLockingFailureException("Draft version changed");
        }
        return draft;
    }

    public ProjectDraftResponse saveOfficers(Jwt jwt, UUID id, ProjectOfficersRequest request) {
        UUID actor = requireAdmin(jwt);
        Project draft = lockedDraft(id, request.version());
        draft.replaceOfficers(resolveOfficers(request), actor);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    EnumMap<Role, UUID> resolveOfficers(ProjectOfficersRequest request) {
        var assignments = new EnumMap<Role, UUID>(Role.class);
        for (var selection : request.officers()) {
            Role role = selection.role();
            if (!role.isProjectOfficer()) {
                throw new IllegalArgumentException("Select PROJECT_HEAD, EE, AE or JE");
            }
            if (assignments.putIfAbsent(role, selection.officerId()) != null) {
                throw new IllegalArgumentException("Select only one officer per role");
            }
            users.findById(selection.officerId())
                    .filter(user -> user.getStatus() == UserStatus.ACTIVE && user.getRole() == role)
                    .orElseThrow(() -> new IllegalArgumentException("Select an active officer for " + role));
        }
        return assignments;
    }

    public ProjectDraftResponse saveTimeline(Jwt jwt, UUID id, ProjectTimelineRequest request) {
        UUID actor = requireAdmin(jwt);
        Project draft = lockedDraft(id, request.getVersion());
        draft.saveTimeline(request.merge(draft.getTimeline()), actor);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    public ProjectDraftResponse saveFinancial(Jwt jwt, UUID id, ProjectFinancialRequest request) {
        UUID actor = requireAdmin(jwt);
        Project draft = lockedDraft(id, request.getVersion());
        draft.saveFinancial(request.merge(draft.getFinancial()), actor);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    public ProjectDraftResponse saveLocations(Jwt jwt, UUID id, ProjectLocationsRequest request) {
        UUID actor = requireAdmin(jwt);
        Project draft = lockedDraft(id, request.version());
        draft.replaceLocations(request.locations(), actor);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    public ProjectDraftResponse saveBasicInfo(Jwt jwt, UUID id, ProjectBasicInfoRequest request) {
        UUID actor = requireAdmin(jwt);
        Project draft = lockedDraft(id, request.getVersion());
        applyBasicInfo(draft, actor, request);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    void applyBasicInfo(Project draft, UUID actor, ProjectBasicInfoRequest request) {
        if (request.getFinancialYear() != null && !years.isSelectable(request.getFinancialYear())) {
            throw new IllegalArgumentException("Select a financial year from the available list");
        }
        checkActive(request.getDivisionId(), divisionRepository, "divisionId");
        checkActive(request.getSchemeId(), schemeRepository, "schemeId");
        checkActive(request.getOrderingAuthorityId(), orderingAuthorityRepository, "orderingAuthorityId");
        checkActive(request.getExecutingAgencyId(), executingAgencyRepository, "executingAgencyId");

        var info = new Project.BasicInfo(
                request.getEntryType() == null ? draft.getEntryType() : request.getEntryType(),
                request.getCsr() == null ? draft.isCsr() : request.getCsr(),
                request.resolveProjectName(draft.getProjectName()),
                request.resolveLegacyReference(draft.getLegacyReference()),
                request.resolveFinancialYear(draft.getFinancialYear()),
                request.resolvePriority(draft.getPriority()),
                request.resolveDescription(draft.getDescription()),
                request.resolveDivisionId(draft.getDivisionId()),
                request.resolveProjectType(draft.getProjectType()),
                request.resolveSchemeId(draft.getSchemeId()),
                request.resolveOrderingAuthorityId(draft.getOrderingAuthorityId()),
                request.resolveExecutingAgencyId(draft.getExecutingAgencyId())
        );
        draft.saveBasicInfo(info, actor);
    }

    private static void checkActive(UUID id, MasterRepository<?> repository, String field) {
        if (id != null && !repository.existsByIdAndActiveTrue(id)) {
            throw new IllegalArgumentException(field + " must reference an active record");
        }
    }
}
