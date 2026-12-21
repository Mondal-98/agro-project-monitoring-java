package com.agro.projectmonitoring.dto.response;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "OTP request response")
public record OtpRequestResponse(

        @Schema(
                example = "If the mobile number is eligible, OTP has been generated"
        )
        String message,

        @Schema(example = "300")
        long expiresInSeconds,

        @Schema(example = "60")
        long resendAfterSeconds
) {
}