package com.agro.projectmonitoring.dto.request;

import com.agro.projectmonitoring.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterUserRequest(

        @NotBlank(message = "Full name is required")
        @Size(
                max = 150,
                message = "Full name cannot exceed 150 characters"
        )
        String fullName,

        @NotBlank(message = "Mobile number is required")
        @Pattern(
                regexp = "^(\\+91|91)?[6-9][0-9]{9}$",
                message = "Enter a valid Indian mobile number"
        )
        String mobileNumber,

        @NotBlank(message = "Employee code is required")
        @Size(
                max = 50,
                message = "Employee code cannot exceed 50 characters"
        )
        String employeeCode,

        @NotNull(message = "Role is required")
        Role role
) {
}