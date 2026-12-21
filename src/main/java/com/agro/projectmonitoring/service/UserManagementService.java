package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.UpdateUserRequest;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.UserMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserManagementService {
    private final UserRepository users;
    private final UserMapper mapper;

    public Page<UserResponse> list(Jwt jwt, int page, int size) {
        User actor = manager(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be nonnegative and size must be 1 to 100");
        }
        PageRequest paging = PageRequest.of(page, size, Sort.by("fullName", "id"));
        Page<User> result = actor.getRole().isGlobal()
                ? users.findByIdNot(actor.getId(), paging)
                : users.findByDepartment_IdAndRoleIn(actor.getDepartment().getId(),
                        actor.getRole().creatableRoles(), paging);
        return result.map(mapper::toResponse);
    }

    public UserResponse get(Jwt jwt, UUID id) {
        return mapper.toResponse(target(jwt, id));
    }

    @Transactional
    public UserResponse update(Jwt jwt, UUID id, UpdateUserRequest request) {
        User user = target(jwt, id);
        String code = request.employeeCode().trim().toUpperCase(Locale.ROOT);
        if (users.findByEmployeeCode(code).filter(other -> !id.equals(other.getId())).isPresent()) {
            throw new DuplicateResourceException("Employee code is already registered");
        }
        user.updateProfile(request.fullName().trim(), code, user.getDepartment());
        return mapper.toResponse(user);
    }

    @Transactional
    public UserResponse setActive(Jwt jwt, UUID id, boolean active) {
        User user = target(jwt, id);
        if (user.getStatus() == UserStatus.LOCKED) {
            throw new ForbiddenOperationException("Cannot change a locked account");
        }
        if (active && user.getStatus() == UserStatus.INACTIVE) {
            user.activate();
        } else if (!active) {
            user.deactivate();
        }
        return mapper.toResponse(user);
    }

    private User manager(Jwt jwt) {
        User actor = CurrentUser.requireActive(jwt, users);
        if (actor.getRole().creatableRoles().isEmpty()
                || (!actor.getRole().isGlobal() && actor.getDepartment() == null)) {
            throw new ForbiddenOperationException("User management is not permitted");
        }
        return actor;
    }

    private User target(Jwt jwt, UUID id) {
        User actor = manager(jwt);
        User user = users.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (id.equals(actor.getId()) || !actor.getRole().creatableRoles().contains(user.getRole())
                || (!actor.getRole().isGlobal() && (user.getDepartment() == null
                || !actor.getDepartment().getId().equals(user.getDepartment().getId())))) {
            throw new ForbiddenOperationException("You cannot manage this user");
        }
        return user;
    }
}
