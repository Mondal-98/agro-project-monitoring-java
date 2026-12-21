package com.agro.projectmonitoring.controller;
import com.agro.projectmonitoring.dto.request.OtpRequest;
import com.agro.projectmonitoring.dto.request.OtpVerifyRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.LoginResponse;
import com.agro.projectmonitoring.dto.response.OtpRequestResponse;
import com.agro.projectmonitoring.service.OtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(
        name = "Authentication",
        description = "Mobile OTP authentication APIs"
)
public class AuthController {

    private final OtpService otpService;

    @PostMapping("/otp/request")
    @Operation(
            summary = "Request login OTP",
            description = """
                    Generates an OTP only for a registered,
                    active user. Development OTP is static 1234.
                    No user registration happens through this API.
                    """,
            security = {}
    )
    public ResponseEntity<
            ApiSuccessResponse<OtpRequestResponse>
            > requestOtp(
            @Valid @RequestBody OtpRequest request,
            HttpServletRequest httpRequest
    ) {
        String ipAddress =
                extractClientIp(httpRequest);

        String userAgent =
                httpRequest.getHeader("User-Agent");

        OtpRequestResponse otpResponse =
                otpService.requestLoginOtp(
                        request,
                        ipAddress,
                        userAgent
                );

        ApiSuccessResponse<OtpRequestResponse> response =
                ApiSuccessResponse.of(
                        HttpStatus.OK.value(),
                        "OTP request processed successfully",
                        otpResponse,
                        httpRequest.getRequestURI()
                );

        return ResponseEntity.ok(response);
    }

    private String extractClientIp(
            HttpServletRequest request
    ) {
        String forwardedFor =
                request.getHeader("X-Forwarded-For");

        if (
                forwardedFor != null
                        && !forwardedFor.isBlank()
        ) {
            return forwardedFor
                    .split(",")[0]
                    .trim();
        }

        return request.getRemoteAddr();
    }

    @PostMapping("/otp/verify")
    @Operation(
            summary = "Verify login OTP",
            description = """
                Verifies the OTP for a registered active user
                and returns a JWT access token.

                Development OTP: 1234
                """,
            security = {}
    )
    public ResponseEntity<
            ApiSuccessResponse<LoginResponse>
            > verifyOtp(
            @Valid
            @RequestBody
            OtpVerifyRequest request,

            HttpServletRequest httpRequest
    ) {
        LoginResponse loginResponse =
                otpService.verifyLoginOtp(request);

        ApiSuccessResponse<LoginResponse> response =
                ApiSuccessResponse.of(
                        HttpStatus.OK.value(),
                        "Login successful",
                        loginResponse,
                        httpRequest.getRequestURI()
                );

        return ResponseEntity.ok(response);
    }
}
