package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.RegisterUserRequest;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.mapper.UserMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.util.MobileNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserRegistrationServiceImpl implements UserRegistrationService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public Set<Role> creatableRoles(Jwt jwt) {
        return CurrentUser.requireActive(jwt, userRepository).getRole().creatableRoles();
    }

    @Override
    @Transactional
    public UserResponse registerUser(RegisterUserRequest request, Jwt jwt) {
        User registrar = CurrentUser.requireActive(jwt, userRepository);
        if (!registrar.getRole().creatableRoles().contains(request.role())) {
            throw new ForbiddenOperationException("You cannot create users with this role");
        }

        String mobile = MobileNumberUtil.normalize(request.mobileNumber());
        String code = request.employeeCode().trim().toUpperCase(Locale.ROOT);
        if (userRepository.existsByMobileNumber(mobile)) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }
        if (userRepository.existsByEmployeeCode(code)) {
            throw new DuplicateResourceException("Employee code is already registered");
        }

        User user = new User(request.fullName().trim(), mobile, code, request.role(),
                null, registrar.getId());
        return userMapper.toResponse(userRepository.save(user));
    }
}
