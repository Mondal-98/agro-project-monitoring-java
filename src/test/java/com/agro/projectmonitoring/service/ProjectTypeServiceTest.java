package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.ProjectTypeRequest;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.master.ProjectType;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.ProjectTypeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectTypeServiceTest {
    private final ProjectTypeRepository projectTypes = mock(ProjectTypeRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ProjectTypeServiceImpl service = new ProjectTypeServiceImpl(projectTypes, users);
    private final UUID actor = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256")
            .claim("userId", actor.toString()).build();
    private final ProjectTypeRequest body = new ProjectTypeRequest("ag", " Agriculture ", null);

    private void login(Role role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(actor);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getRole()).thenReturn(role);
        when(users.findById(actor)).thenReturn(Optional.of(user));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdministratorsCanCreate(Role role) {
        login(role);
        if (role != Role.CMD && role != Role.DEVELOPER_ADMIN) {
            assertThrows(ForbiddenOperationException.class, () -> service.create(jwt, body));
            assertThrows(ForbiddenOperationException.class, () -> service.list(jwt, "", null, 0, 20));
            verifyNoInteractions(projectTypes);
            return;
        }
        when(projectTypes.saveAndFlush(any(ProjectType.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.create(jwt, body);
        assertEquals("AG", result.code());
        assertEquals("Agriculture", result.name());
        assertEquals(actor, result.createdBy());
        assertTrue(result.active());
    }

    @Test
    void rejectsDuplicateBeforeSaving() {
        login(Role.CMD);
        when(projectTypes.existsByCodeIgnoreCaseOrNameIgnoreCase("AG", "Agriculture")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> service.create(jwt, body));
        verify(projectTypes, never()).saveAndFlush(any(ProjectType.class));
    }

    @Test
    void preservesCreatorOnUpdateAndDeactivation() {
        login(Role.DEVELOPER_ADMIN);
        UUID creator = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        var projectType = new ProjectType("OLD", "Old", null, creator);
        when(projectTypes.findById(id)).thenReturn(Optional.of(projectType));
        when(projectTypes.saveAndFlush(projectType)).thenReturn(projectType);
        service.update(jwt, id, body);
        var result = service.changeStatus(jwt, id, false);
        assertEquals("AG", result.code());
        assertFalse(result.active());
        assertEquals(creator, result.createdBy());
        assertEquals(actor, result.updatedBy());
    }

    @Test
    void filtersActiveTypesAndTrimsSearch() {
        login(Role.CMD);
        var pageable = org.springframework.data.domain.PageRequest.of(0, 20,
                org.springframework.data.domain.Sort.by("name", "id"));
        when(projectTypes.search("AG", true, pageable))
                .thenReturn(org.springframework.data.domain.Page.empty());
        assertTrue(service.list(jwt, " AG ", true, 0, 20).isEmpty());
        verify(projectTypes).search("AG", true, pageable);
    }

    @Test
    void rejectsInvalidPageSize() {
        login(Role.CMD);
        assertThrows(IllegalArgumentException.class, () -> service.list(jwt, "", null, 0, 101));
        verifyNoInteractions(projectTypes);
    }
}
