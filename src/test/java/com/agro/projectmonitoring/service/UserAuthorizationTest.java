package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.RegisterUserRequest;
import com.agro.projectmonitoring.dto.request.UpdateUserRequest;
import com.agro.projectmonitoring.entity.Department;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.mapper.UserMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static com.agro.projectmonitoring.enums.Role.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserAuthorizationTest {
    private final UserRepository users = mock(UserRepository.class);
    private final Department own = mock(Department.class);
    private final UUID deptId = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256")
            .claim("userId", id.toString()).build();
    private final UserRegistrationServiceImpl registration =
            new UserRegistrationServiceImpl(users, new UserMapper());
    private final UserManagementService management = new UserManagementService(users, new UserMapper());

    private User login(Role role) {
        User actor = mock(User.class);
        when(actor.getId()).thenReturn(id);
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(actor.getRole()).thenReturn(role);
        when(actor.getDepartment()).thenReturn(role.isGlobal() ? null : own);
        when(own.getId()).thenReturn(deptId);
        when(users.findById(id)).thenReturn(Optional.of(actor));
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        return actor;
    }

    private RegisterUserRequest request(Role role) {
        return new RegisterUserRequest("Test", "+919876543210", "emp1", role);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void creationMatrix(Role creator) {
        login(creator);
        int saved = 0;
        for (Role role : Role.values()) {
            boolean allowed = creator == CMD || creator == DEVELOPER_ADMIN
                    || creator == PROJECT_HEAD && (role == EE || role == AE || role == JE)
                    || creator == EE && (role == AE || role == JE)
                    || creator == AE && role == JE;
            var body = request(role);
            if (allowed) {
                var response = registration.registerUser(body, jwt);
                assertEquals(role, response.role());
                assertNull(response.departmentId());
                assertEquals(id, response.createdByUserId());
                saved++;
            } else {
                assertThrows(ForbiddenOperationException.class, () -> registration.registerUser(body, jwt));
            }
        }
        verify(users, times(saved)).save(any(User.class));
    }

    @Test
    void inactiveRegistrarCannotCreateUsers() {
        User actor = login(EE);
        when(actor.getStatus()).thenReturn(UserStatus.INACTIVE);
        assertThrows(ForbiddenOperationException.class, () -> registration.registerUser(request(JE), jwt));
        verify(users, never()).save(any());
    }

    @Test
    void managementBoundaries() {
        login(AE);
        User user = new User("Test", "9876543210", "E1", JE, own, id);
        when(users.findById(target)).thenReturn(Optional.of(user));
        management.update(jwt, target, new UpdateUserRequest("Edited", "e2"));
        assertEquals("E2", user.getEmployeeCode());
        assertEquals(UserStatus.INACTIVE, management.setActive(jwt, target, false).status());
        assertEquals(UserStatus.ACTIVE, management.setActive(jwt, target, true).status());
        user.updateProfile("Edited", "E2", mock(Department.class));
        assertThrows(ForbiddenOperationException.class, () -> management.get(jwt, target));
        when(users.findById(target)).thenReturn(Optional.of(new User("Peer", "9876543211", "E3", AE, own, id)));
        assertThrows(ForbiddenOperationException.class, () -> management.setActive(jwt, target, false));
    }

    @Test
    void adminCannotDeactivateSelfOrUnlock() {
        login(CMD);
        assertThrows(ForbiddenOperationException.class, () -> management.setActive(jwt, id, false));
        User locked = mock(User.class);
        when(locked.getRole()).thenReturn(JE);
        when(locked.getStatus()).thenReturn(UserStatus.LOCKED);
        when(users.findById(target)).thenReturn(Optional.of(locked));
        assertThrows(ForbiddenOperationException.class, () -> management.setActive(jwt, target, true));
    }
}
