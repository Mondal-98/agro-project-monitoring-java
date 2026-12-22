package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.DocumentTypeRequest;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.master.DocumentType;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.DocumentTypeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DocumentTypeServiceTest {
    private final DocumentTypeRepository documentTypes = mock(DocumentTypeRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final DocumentTypeServiceImpl service = new DocumentTypeServiceImpl(documentTypes, users);
    private final UUID actor = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256")
            .claim("userId", actor.toString()).build();
    private final DocumentTypeRequest body = new DocumentTypeRequest("sanction_order", " Sanction Order ", null);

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
            verifyNoInteractions(documentTypes);
            return;
        }
        when(documentTypes.saveAndFlush(any(DocumentType.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.create(jwt, body);
        assertEquals("SANCTION_ORDER", result.code());
        assertEquals("Sanction Order", result.name());
        assertEquals(actor, result.createdBy());
        assertTrue(result.active());
    }

    @Test
    void rejectsDuplicateBeforeSaving() {
        login(Role.CMD);
        when(documentTypes.existsByCodeIgnoreCaseOrNameIgnoreCase("SANCTION_ORDER", "Sanction Order")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> service.create(jwt, body));
        verify(documentTypes, never()).saveAndFlush(any(DocumentType.class));
    }

    @Test
    void preservesCreatorOnUpdateAndDeactivation() {
        login(Role.DEVELOPER_ADMIN);
        UUID creator = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        var documentType = new DocumentType("OLD", "Old", null, creator);
        when(documentTypes.findById(id)).thenReturn(Optional.of(documentType));
        when(documentTypes.saveAndFlush(documentType)).thenReturn(documentType);
        service.update(jwt, id, body);
        var result = service.changeStatus(jwt, id, false);
        assertEquals("SANCTION_ORDER", result.code());
        assertFalse(result.active());
        assertEquals(creator, result.createdBy());
        assertEquals(actor, result.updatedBy());
    }

    @Test
    void filtersActiveTypesAndTrimsSearch() {
        login(Role.CMD);
        var pageable = org.springframework.data.domain.PageRequest.of(0, 20,
                org.springframework.data.domain.Sort.by("name", "id"));
        when(documentTypes.search("SANCTION_ORDER", true, pageable))
                .thenReturn(org.springframework.data.domain.Page.empty());
        assertTrue(service.list(jwt,  " SANCTION_ORDER ", true, 0, 20).isEmpty());
        verify(documentTypes).search("SANCTION_ORDER", true, pageable);
    }

    @Test
    void rejectsInvalidPageSize() {
        login(Role.CMD);
        assertThrows(IllegalArgumentException.class, () -> service.list(jwt, "", null, 0, 101));
        verifyNoInteractions(documentTypes);
    }

    @Test
    void editingDetailsDoesNotReactivateDisabledType() {
        login(Role.CMD);
        UUID id = UUID.randomUUID();
        var type = new DocumentType("OLD", "Old", null, actor);
        type.changeStatus(false, actor);
        when(documentTypes.findById(id)).thenReturn(Optional.of(type));
        when(documentTypes.saveAndFlush(type)).thenReturn(type);

        var result = service.update(jwt, id, body);
        assertEquals("Sanction Order", result.name());
        assertFalse(result.active());
    }
}
