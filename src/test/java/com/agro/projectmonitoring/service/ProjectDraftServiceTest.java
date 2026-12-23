package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.CreateProjectDraftRequest;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.*;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.agro.projectmonitoring.enums.ProjectSubmissionStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectDraftServiceTest {
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ProjectDraftService service = new ProjectDraftService(projects, users);
    private final UUID actorId = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final User actor = mock(User.class);
    private final Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256")
            .claim("userId", actorId.toString()).build();
    private final CreateProjectDraftRequest empty = new CreateProjectDraftRequest(null, null, null);

    ProjectDraftServiceTest() {
        when(users.findById(actorId)).thenReturn(Optional.of(actor));
        when(actor.getId()).thenReturn(actorId);
        when(actor.getRole()).thenReturn(Role.CMD);
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void enforcesRoleAndDefaults(Role role) {
        when(actor.getRole()).thenReturn(role);
        if (role != Role.CMD && role != Role.DEVELOPER_ADMIN) {
            assertDenied();
            return;
        }
        when(projects.saveAndFlush(any(Project.class))).thenAnswer(call -> call.getArgument(0));
        var draft = service.create(jwt, empty);
        assertEquals(DRAFT, draft.submissionStatus());
        assertEquals(ProjectEntryType.NEW, draft.entryType());
        assertNull(draft.projectName());
        assertNull(draft.projectCode());
        assertFalse(draft.csr());
        assertEquals(actorId, draft.createdBy());
        assertEquals(actorId, draft.updatedBy());
    }

    private void assertDenied() {
        assertThrows(ForbiddenOperationException.class, () -> service.create(jwt, empty));
        assertThrows(ForbiddenOperationException.class, () -> service.list(jwt, 0, 20));
        assertThrows(ForbiddenOperationException.class, () -> service.resume(jwt, id));
        assertThrows(ForbiddenOperationException.class, () -> service.discard(jwt, id));
        verifyNoInteractions(projects);
    }

    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"INACTIVE", "LOCKED"})
    void rejectsDisabledAdmins(UserStatus status) {
        when(actor.getStatus()).thenReturn(status);
        assertDenied();
    }

    @Test
    void createsHistoricalCsrDraft() {
        when(projects.saveAndFlush(any(Project.class))).thenAnswer(call -> call.getArgument(0));
        var input = new CreateProjectDraftRequest("  Canal  ", ProjectEntryType.EXISTING, true);
        var result = service.create(jwt, input);
        assertTrue(result.csr());
        assertEquals("Canal", result.projectName());
        assertEquals(ProjectEntryType.EXISTING, result.entryType());
        assertNull(result.projectCode());
    }

    @Test
    void listsOnlyDraftsAndChecksPageLimits() {
        var page = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "updatedAt", "id"));
        var draft = Project.draft("Canal", null, false, actorId);
        when(projects.findBySubmissionStatus(DRAFT, page)).thenReturn(new PageImpl<>(List.of(draft)));
        assertEquals("Canal", service.list(jwt, 0, 20).getContent().getFirst().projectName());
        assertThrows(IllegalArgumentException.class, () -> service.list(jwt, -1, 20));
        assertThrows(IllegalArgumentException.class, () -> service.list(jwt, 0, 101));
    }

    @Test
    void sharedDraftPreservesCreatorOnDiscard() {
        UUID creator = UUID.randomUUID();
        Project draft = Project.draft("Canal", null, true, creator);
        when(projects.findByIdAndSubmissionStatus(id, DRAFT)).thenReturn(Optional.of(draft));
        when(projects.findLockedByIdAndSubmissionStatus(id, DRAFT)).thenReturn(Optional.of(draft));
        assertTrue(service.resume(jwt, id).csr());
        service.discard(jwt, id);
        assertEquals(DISCARDED, draft.getSubmissionStatus());
        assertEquals(creator, draft.getCreatedBy());
        assertEquals(actorId, draft.getUpdatedBy());
        verify(projects, never()).delete(any(Project.class));
    }

    @Test
    void missingOrNonDraftIdIsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> service.resume(jwt, id));
        assertThrows(ResourceNotFoundException.class, () -> service.discard(jwt, id));
        verify(projects).findByIdAndSubmissionStatus(id, DRAFT);
        verify(projects).findLockedByIdAndSubmissionStatus(id, DRAFT);
    }

    @ParameterizedTest
    @EnumSource(value = ProjectSubmissionStatus.class, names = {"SUBMITTED", "DISCARDED"})
    void refusesInvalidDiscardTransition(ProjectSubmissionStatus status) {
        Project project = Project.draft("Canal", null, false, actorId);
        ReflectionTestUtils.setField(project, "submissionStatus", status);
        assertThrows(IllegalStateException.class, () -> project.discard(UUID.randomUUID()));
        assertEquals(status, project.getSubmissionStatus());
        assertEquals(actorId, project.getUpdatedBy());
    }
}
