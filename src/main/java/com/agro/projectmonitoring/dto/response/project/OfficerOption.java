package com.agro.projectmonitoring.dto.response.project;

import com.agro.projectmonitoring.enums.Role;

import java.util.UUID;

public record OfficerOption(UUID id, String fullName, String employeeCode, Role role) {}
