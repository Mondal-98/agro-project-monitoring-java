package com.agro.projectmonitoring.dto.response;


import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String mobileNumber,
        String employeeCode,
        Role role,
        UserStatus status,
        UUID departmentId,
        String departmentCode,
        String departmentName,
        boolean mobileVerified,
        UUID createdByUserId,
        Instant createdAt
) {
}