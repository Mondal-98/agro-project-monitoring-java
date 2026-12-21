package com.agro.projectmonitoring.controller;

import com.agro.projectmonitoring.dto.request.UpdateUserRequest;
import com.agro.projectmonitoring.dto.request.UserStatusRequest;
import com.agro.projectmonitoring.dto.response.ApiSuccessResponse;
import com.agro.projectmonitoring.dto.response.UserResponse;
import com.agro.projectmonitoring.service.UserManagementService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
@Tag(name = "Users")
@SecurityRequirement(name = "bearerAuth")
public class UserManagementController {
    private final UserManagementService service;

    @GetMapping
    public ApiSuccessResponse<Page<UserResponse>> listUsers(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "Users retrieved", service.list(jwt, page, size), request.getRequestURI());
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<UserResponse> getUser(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "User retrieved", service.get(jwt, id), request.getRequestURI());
    }

    @PutMapping("/{id}")
    public ApiSuccessResponse<UserResponse> updateUser(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "User updated", service.update(jwt, id, body), request.getRequestURI());
    }

    @PatchMapping("/{id}/status")
    public ApiSuccessResponse<UserResponse> changeUserStatus(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody UserStatusRequest body, HttpServletRequest request) {
        return ApiSuccessResponse.of(200, "User status updated",
                service.setActive(jwt, id, body.active()), request.getRequestURI());
    }
}
