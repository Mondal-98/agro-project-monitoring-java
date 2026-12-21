package com.agro.projectmonitoring.controller;
import com.agro.projectmonitoring.dto.request.RegisterUserRequest;
import com.agro.projectmonitoring.dto.response.ApiErrorResponse;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.service.UserRegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.agro.projectmonitoring.enums.Role;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user-registration")
@RequiredArgsConstructor
@Tag(
        name = "User Registration",
        description = "APIs for registering system users"
)
public class UserRegistrationController {

    private final UserRegistrationService
            userRegistrationService;

    @GetMapping("/roles")
    @Operation(summary = "List roles you can create", security = @SecurityRequirement(name = "bearerAuth"))
    public ApiSuccessResponse<Set<Role>> roles(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Available roles", userRegistrationService.creatableRoles(jwt),
                request.getRequestURI());
    }

    @PostMapping("/register")
    @PreAuthorize(
            "hasAnyRole('CMD', 'DEVELOPER_ADMIN', 'PROJECT_HEAD', 'EE', 'AE')"
    )
    @Operation(
            summary = "Create a user",
            description = """
                CMD and DEVELOPER_ADMIN can create all roles. New users start without a department.
                """,
            security = {
                    @SecurityRequirement(name = "bearerAuth")
            }
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "User registered successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid registration request",
                    content = @Content(
                            schema = @Schema(
                                    implementation =
                                            ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Registration not permitted"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description =
                            "Mobile number or employee code already exists"
            )
    })
    public ResponseEntity<ApiSuccessResponse<UserResponse>>
    registerUser(
            @Valid
            @RequestBody
            RegisterUserRequest request,

            @AuthenticationPrincipal Jwt jwt,

            HttpServletRequest httpRequest
    ) {


        UserResponse userResponse =
                userRegistrationService.registerUser(
                        request,
                        jwt
                );

        ApiSuccessResponse<UserResponse> response =
                ApiSuccessResponse.of(
                        HttpStatus.CREATED.value(),
                        "User registered successfully",
                        userResponse,
                        httpRequest.getRequestURI()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
