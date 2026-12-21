package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.mapper.UserMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getMyProfile(Jwt jwt) {
        return userMapper.toResponse(CurrentUser.requireActive(jwt, userRepository));
    }
}
