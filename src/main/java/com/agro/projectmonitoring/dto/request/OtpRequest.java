package com.agro.projectmonitoring.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpRequest(

        @NotBlank(message = "Mobile number is required")
        @Pattern(
                regexp = "^(\\+91|91)?[6-9][0-9]{9}$",
                message = "Enter a valid Indian mobile number"
        )
        String mobileNumber
) {
}
