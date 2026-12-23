package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.*;
import com.agro.projectmonitoring.dto.request.project.ProjectUpdateRequest.*;
import com.agro.projectmonitoring.dto.response.project.*;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.*;
import com.agro.projectmonitoring.enums.*;
import com.agro.projectmonitoring.exception.*;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.DocumentTypeRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;
import java.util.function.BiConsumer;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class ProjectUpdateService {
    private final ProjectRepository projects;
    private final UserRepository users;
    private final ProjectCreationService creation;
    private final ProjectSubmissionValidator validator;
    private final ProjectDocumentService documents;
    private final ProjectUpdateAudit audit;
    private final ProjectFormService forms;
    private final DocumentTypeRepository documentTypes;
    private final JdbcTemplate jdbc;

    public record State(Long version, List<ProjectActivity> activity) {}
    public record Options(Long version, Role role, boolean editSections, boolean changeEE,
                          ProjectFormOptionsResponse masters, List<MasterOption> documentTypes,
                          List<OfficerOption> officers) {}

    private static boolean manager(Role role) {
        return role.isGlobal() || role == Role.PROJECT_HEAD || role == Role.EE;
    }

    private Project accessible(User user, UUID id, boolean lock) {
        var result = lock ? projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.SUBMITTED)
                : projects.findByIdAndSubmissionStatus(id, ProjectSubmissionStatus.SUBMITTED);
        return result.filter(p -> user.getRole().isGlobal() || (user.getRole().isProjectOfficer()
                        && user.getId().equals(p.getOfficers().get(user.getRole()))))
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    @Transactional(readOnly = true)
    public State activity(Jwt jwt, UUID id) {
        var p = accessible(CurrentUser.requireActive(jwt, users), id, false);
        return new State(p.getVersion(), p.getActivity());
    }

    @Transactional(readOnly = true)
    public Options options(Jwt jwt, UUID id) {
        var user = CurrentUser.requireActive(jwt, users);
        var p = accessible(user, id, false);
        Role role = user.getRole();
        if (!manager(role)) {
            return new Options(p.getVersion(), role, false, false, null,
                    documentTypes.findByActiveTrueOrderByNameAscIdAsc(), List.of());
        }
        var options = forms.activeOptions();
        var choices = new ArrayList<OfficerOption>();
        for (Role candidate : Role.values()) {
            if (candidate.isProjectOfficer() && !(role == Role.EE && candidate == Role.EE)) {
                choices.addAll(users.findByRoleAndStatusOrderByFullNameAscEmployeeCodeAsc(candidate, UserStatus.ACTIVE));
            }
        }
        return new Options(p.getVersion(), role, true, role != Role.EE, options, options.documentTypes(), choices);
    }

    private ProjectDraftResponse change(Jwt jwt, UUID id, Long version, String section,
                                        boolean managementOnly, BiConsumer<Project, User> edit) {
        User user = CurrentUser.requireActive(jwt, users);
        Project p = accessible(user, id, true);
        if (managementOnly && !manager(user.getRole())) {
            throw new ForbiddenOperationException("This section requires project management access");
        }
        if (!p.getVersion().equals(version)) {
            throw new OptimisticLockingFailureException("Project version changed");
        }
        String before = audit.snapshot(p);
        edit.accept(p, user);
        var saved = projects.saveAndFlush(p);
        audit.log(saved, user, section, before);
        return ProjectDraftMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProjectUpdateAudit.Entry> history(Jwt jwt, UUID id, long beforeId, int size) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only global administrators can inspect update logs");
        }
        accessible(user, id, false);
        return audit.history(id, beforeId, size);
    }

    public ProjectDraftResponse basicInfo(Jwt jwt, UUID id, ProjectBasicInfoRequest input) {
        return change(jwt, id, input.getVersion(), "BASIC_INFO", true, (p, user) -> {
            if (!Objects.equals(p.getFinancialYear(), input.resolveFinancialYear(p.getFinancialYear()))) {
                throw new IllegalArgumentException("The financial year is fixed by the submitted project code");
            }
            creation.applyBasicInfo(p, user.getId(), input);
            validateSection(p, ProjectSubmissionValidator.Section.BASIC_INFO);
        });
    }

    public ProjectDraftResponse locations(Jwt jwt, UUID id, ProjectLocationsRequest input) {
        return change(jwt, id, input.version(), "LOCATIONS", true, (p, user) -> {
            p.replaceLocations(input.locations(), user.getId());
            validateSection(p, ProjectSubmissionValidator.Section.LOCATIONS);
        });
    }

    public ProjectDraftResponse financial(Jwt jwt, UUID id, ProjectFinancialRequest input) {
        return change(jwt, id, input.getVersion(), "FINANCIAL", true, (p, user) -> {
            p.saveFinancial(input.merge(p.getFinancial()), user.getId());
            validateSection(p, ProjectSubmissionValidator.Section.FINANCIAL);
        });
    }

    public ProjectDraftResponse timeline(Jwt jwt, UUID id, ProjectTimelineRequest input) {
        return change(jwt, id, input.getVersion(), "TIMELINE", true, (p, user) -> {
            p.saveTimeline(input.merge(p.getTimeline()), user.getId());
            validateSection(p, ProjectSubmissionValidator.Section.TIMELINE);
            ProjectExtensionWorkflow.reconcile(p, user);
        });
    }

    public ProjectDraftResponse officers(Jwt jwt, UUID id, ProjectOfficersRequest input) {
        return change(jwt, id, input.version(), "OFFICERS", true, (p, user) -> {
            var assignments = creation.resolveOfficers(input);
            if (user.getRole() == Role.EE && !user.getId().equals(assignments.get(Role.EE))) {
                throw new ForbiddenOperationException("EE cannot remove or replace the assigned EE");
            }
            p.replaceOfficers(assignments, user.getId());
            validateSection(p, ProjectSubmissionValidator.Section.OFFICERS);
        });
    }

    private void validateSection(Project p, ProjectSubmissionValidator.Section section) {
        var errors = validator.validate(p, EnumSet.of(section));
        if (!errors.isEmpty()) throw new ProjectSubmissionException(errors);
    }

    public ProjectDraftResponse progress(Jwt jwt, UUID id, Progress input) {
        return change(jwt, id, input.version(), "PROGRESS", false, (p, user) -> {
            if ((input.physicalProgress() == null) != (input.progressAsOfDate() == null)) {
                throw new IllegalArgumentException("Provide physical progress and its date together");
            }
            if (input.physicalProgress() == null && blank(input.note()) && blank(input.requirement())) {
                throw new IllegalArgumentException("Provide physical progress, a note or a requirement");
            }
            if (input.physicalProgress() != null) {
                var t = p.getTimeline();
                if (input.progressAsOfDate().isBefore(t.progressAsOfDate())
                        || t.projectStatus() == ProjectStatus.COMPLETED) {
                    throw new IllegalArgumentException("Cannot backdate progress or change a completed project");
                }
                p.saveTimeline(new ProjectTimeline(t.workOrderStartDate(), t.expectedCompletionDate(),
                        t.actualCompletionDate(), input.progressAsOfDate(), input.physicalProgress(),
                        t.financialProgress(), t.projectStatus(), t.reportingFrequency()), user.getId());
            }
            p.recordActivity(new ProjectActivity(ProjectActivity.Action.PROGRESS, user.getId(), user.getRole(),
                    Instant.now(), input.note(), input.requirement(), input.physicalProgress(),
                    input.progressAsOfDate(), null, null, null, null));
        });
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    public ProjectDraftResponse upload(Jwt jwt, UUID id, ProjectDocumentRequest input, List<MultipartFile> files) {
        return change(jwt, id, input.version(), "DOCUMENT_UPLOAD", false, (p, user) ->
                documents.attach(p, user.getId(), input, files, !manager(user.getRole())));
    }

    public ProjectDraftResponse remove(Jwt jwt, UUID id, UUID documentId, Long version) {
        var result = change(jwt, id, version, "DOCUMENT_REMOVE", true, (p, user) -> {
            var document = p.getDocuments().stream().filter(d -> d.id().equals(documentId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
            p.removeDocument(document, user.getId());
        });
        jdbc.update("delete from project_document_files where id = ?", documentId.toString());
        return result;
    }

    public State request(Jwt jwt, UUID id, Extension input) {
        change(jwt, id, input.version(), "EXTENSION_REQUEST", false,
                (p, user) -> ProjectExtensionWorkflow.request(p, user, input));
        return activity(jwt, id);
    }

    public State review(Jwt jwt, UUID id, UUID requestId, Review input) {
        change(jwt, id, input.version(), "EXTENSION_" + input.decision(), false,
                (p, user) -> ProjectExtensionWorkflow.review(p, user, requestId, input));
        return activity(jwt, id);
    }

    public State acknowledge(Jwt jwt, UUID id, UUID requestId, Long version) {
        change(jwt, id, version, "EXTENSION_ACKNOWLEDGE", false,
                (p, user) -> ProjectExtensionWorkflow.acknowledge(p, user, requestId));
        return activity(jwt, id);
    }
}
