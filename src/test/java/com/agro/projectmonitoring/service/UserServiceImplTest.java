package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.entity.Department;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.UserMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceImplTest {

    private final UUID id = UUID.randomUUID();
    private final UserRepository repository = mock(UserRepository.class);
    private final UserService service = new UserServiceImpl(repository, new UserMapper());

    private Jwt.Builder token() {
        return Jwt.withTokenValue("test").header("alg", "test").subject("test-user");
    }

    private Jwt authenticatedToken() {
        return token().claim("userId", id.toString()).build();
    }

    private User existingUser(UserStatus status) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getStatus()).thenReturn(status);
        when(repository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void returnsCurrentProfileFromDatabase() {
        User user = existingUser(UserStatus.ACTIVE);
        when(user.getFullName()).thenReturn("Updated Name");
        UserResponse profile = service.getMyProfile(authenticatedToken());
        assertEquals(id, profile.id());
        assertEquals("Updated Name", profile.fullName());
        assertEquals(UserStatus.ACTIVE, profile.status());
    }

    @Test
    void includesAssignedDepartment() {
        User user = existingUser(UserStatus.ACTIVE);
        Department department = mock(Department.class);
        UUID departmentId = UUID.randomUUID();
        when(department.getId()).thenReturn(departmentId);
        when(department.getCode()).thenReturn("CIVIL");
        when(department.getName()).thenReturn("Civil Engineering");
        when(user.getDepartment()).thenReturn(department);

        UserResponse profile = service.getMyProfile(authenticatedToken());
        assertEquals(departmentId, profile.departmentId());
        assertEquals("CIVIL", profile.departmentCode());
        assertEquals("Civil Engineering", profile.departmentName());
    }

    @Test
    void allowsUsersWithoutDepartment() {
        existingUser(UserStatus.ACTIVE);
        UserResponse profile = service.getMyProfile(authenticatedToken());
        assertNull(profile.departmentId());
        assertNull(profile.departmentCode());
        assertNull(profile.departmentName());
    }

    @Test
    void rejectsInactiveAccount() {
        existingUser(UserStatus.INACTIVE);
        assertThrows(ForbiddenOperationException.class, () -> service.getMyProfile(authenticatedToken()));
    }

    @Test
    void rejectsLockedAccount() {
        existingUser(UserStatus.LOCKED);
        assertThrows(ForbiddenOperationException.class, () -> service.getMyProfile(authenticatedToken()));
    }

    @Test
    void reportsMissingUser() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getMyProfile(authenticatedToken()));
    }

    @Test
    void rejectsMissingUserIdBeforeLookup() {
        assertThrows(InvalidBearerTokenException.class, () -> service.getMyProfile(token().build()));
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsMalformedUserIdsBeforeLookup() {
        for (Object value : new Object[]{"invalid", "1-2-3-4-5", 123}) {
            Jwt jwt = token().claim("userId", value).build();
            assertThrows(InvalidBearerTokenException.class, () -> service.getMyProfile(jwt));
        }
        verifyNoInteractions(repository);
    }
}
