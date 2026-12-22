package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.OrderingAuthorityRequest;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.master.OrderingAuthority;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.OrderingAuthorityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderingAuthorityServiceTest {
    private final OrderingAuthorityRepository authorities = mock(OrderingAuthorityRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final OrderingAuthorityServiceImpl service = new OrderingAuthorityServiceImpl(authorities, users);
    private final UUID actor = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256")
            .claim("userId", actor.toString()).build();
    private final OrderingAuthorityRequest body = new OrderingAuthorityRequest("ag", " Agriculture ", null);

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
            verifyNoInteractions(authorities);
            return;
        }
        when(authorities.saveAndFlush(any(OrderingAuthority.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.create(jwt, body);
        assertEquals("AG", result.code());
        assertEquals("Agriculture", result.name());
        assertEquals(actor, result.createdBy());
        assertTrue(result.active());
    }

    @Test
    void rejectsDuplicateBeforeSaving() {
        login(Role.CMD);
        when(authorities.existsByCodeIgnoreCaseOrNameIgnoreCase("AG", "Agriculture")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> service.create(jwt, body));
        verify(authorities, never()).saveAndFlush(any(OrderingAuthority.class));
    }

    @Test
    void preservesCreatorOnUpdateAndDeactivation() {
        login(Role.DEVELOPER_ADMIN);
        UUID creator = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        var authority = new OrderingAuthority("OLD", "Old", null, creator);
        when(authorities.findById(id)).thenReturn(Optional.of(authority));
        when(authorities.saveAndFlush(authority)).thenReturn(authority);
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
        when(authorities.search("AG", true, pageable))
                .thenReturn(org.springframework.data.domain.Page.empty());
        assertTrue(service.list(jwt, " AG ", true, 0, 20).isEmpty());
        verify(authorities).search("AG", true, pageable);
    }

    @Test
    void rejectsInvalidPageSize() {
        login(Role.CMD);
        assertThrows(IllegalArgumentException.class, () -> service.list(jwt, "", null, 0, 101));
        verifyNoInteractions(authorities);
    }

    @Test
    void rejectsDuplicateCodeWhenEditingAnotherAuthority() {
        login(Role.CMD);
        UUID id = UUID.randomUUID();
        var authority = new OrderingAuthority("OLD", "Original", null, actor);
        when(authorities.findById(id)).thenReturn(Optional.of(authority));
        when(authorities.existsByCodeIgnoreCaseAndIdNot(body.code(), id)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.update(jwt, id, body));
        assertEquals("OLD", authority.getCode());
        verify(authorities, never()).saveAndFlush(any(OrderingAuthority.class));
    }
}
