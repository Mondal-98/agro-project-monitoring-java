package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.RegisterUserRequest;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.enums.Role;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;

public interface UserRegistrationService {
    UserResponse registerUser(RegisterUserRequest request, Jwt jwt);
    Set<Role> creatableRoles(Jwt jwt);
}
