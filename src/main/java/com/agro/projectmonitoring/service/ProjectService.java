package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.ProjectFilter;
import com.agro.projectmonitoring.dto.response.project.*;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.project.ProjectReadRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ProjectService {
    private final UserRepository users;
    private final ProjectReadRepository reads;
    private final ProjectRepository projects;

    public Page<ProjectListItem> list(Jwt jwt, ProjectFilter filter) {
        return reads.list(CurrentUser.requireActive(jwt, users), filter);
    }

    public ProjectDetailsResponse details(Jwt jwt, UUID id) {
        var actor = CurrentUser.requireActive(jwt, users);
        var item = reads.findVisible(actor, id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        var project = projects.findByIdAndSubmissionStatus(id, ProjectSubmissionStatus.SUBMITTED)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        var assignments = project.getOfficers();
        var byId = users.findAllById(assignments.values()).stream()
                .collect(Collectors.toMap(user -> user.getId(), user -> user));
        var officers = assignments.entrySet().stream().map(entry -> {
            var user = byId.get(entry.getValue());
            return new OfficerOption(user.getId(), user.getFullName(), user.getEmployeeCode(), entry.getKey());
        }).toList();
        return new ProjectDetailsResponse(ProjectDraftMapper.toResponse(project), item.divisionName(),
                item.projectTypeName(), item.schemeName(), item.orderingAuthorityName(), item.executingAgencyName(),
                officers);
    }
}
