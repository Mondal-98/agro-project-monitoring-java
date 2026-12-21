package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.UserResponse;
import org.springframework.security.oauth2.jwt.Jwt;

public interface UserService {
    UserResponse getMyProfile(Jwt jwt);
}
