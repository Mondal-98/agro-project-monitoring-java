package com.agro.projectmonitoring.controller;

import com.agro.projectmonitoring.dto.response.ApiErrorResponse;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
@Tag(name = "Users")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Get the signed-in user's current profile",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Profile retrieved", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Missing or invalid access token")
    @ApiResponse(responseCode = "403", description = "Account is inactive or locked")
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    @ApiResponse(responseCode = "500", description = "Unexpected server error")
    public ApiSuccessResponse<UserResponse> getMyProfile(
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return ApiSuccessResponse.of(HttpStatus.OK.value(), "User profile fetched successfully",
                userService.getMyProfile(jwt), request.getRequestURI());
    }

    @ExceptionHandler(InvalidBearerTokenException.class)
    public ResponseEntity<ApiErrorResponse> invalidIdentity(HttpServletRequest request) {
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"")
                .body(new ApiErrorResponse(false, status.value(), status.getReasonPhrase(),
                        "Invalid user identity", request.getRequestURI(), null, Instant.now()));
    }
}
