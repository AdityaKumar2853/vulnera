package com.vulnera.backend.controller;

import com.vulnera.backend.dto.UserProfileResponseDto;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "User Management", description = "Endpoints for accessing user profile statistics and information.")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get user profile details", description = "Retrieves registration information and security roles of the logged-in user.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User profile retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "User is not authenticated")
    })
    public ResponseEntity<UserProfileResponseDto> getUserProfile(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.debug("REST request to fetch user profile for: {}", userPrincipal.getUsername());
        UserProfileResponseDto userProfile = authService.getUserProfile(userPrincipal);
        return ResponseEntity.ok(userProfile);
    }
}
