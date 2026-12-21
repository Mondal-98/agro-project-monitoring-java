package com.agro.projectmonitoring.dto.response;

import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;

import java.util.UUID;

public record LoginUserResponse(
        UUID id,
        String fullName,
        String mobileNumber,
        String employeeCode,
        Role role,
        UserStatus status,
        UUID departmentId,
        String departmentCode,
        String departmentName
) {
}