package com.vulnera.backend.controller;

import com.vulnera.backend.dto.*;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication Management", description = "Endpoints for user registration, authentication, token rotation, and logging out.")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user account", description = "Creates a new user profile with encrypted password and default ROLE_USER permissions.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User registered successfully"),
            @ApiResponse(responseCode = "400", description = "Username/Email already exists or request validation failed")
    })
    public ResponseEntity<Map<String, String>> registerUser(@Valid @RequestBody RegisterRequestDto registerRequest) {
        log.info("REST request to register user: {}", registerRequest.getUsername());
        authService.registerUser(registerRequest);
        Map<String, String> response = new HashMap<>();
        response.put("message", "User registered successfully");
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user credentials", description = "Authenticates username and password and returns access JWT and Refresh tokens.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Authentication successful"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials supplied")
    })
    public ResponseEntity<JwtResponseDto> authenticateUser(@Valid @RequestBody LoginRequestDto loginRequest) {
        log.info("REST request to login user: {}", loginRequest.getUsername());
        JwtResponseDto jwtResponse = authService.authenticateUser(loginRequest);
        return ResponseEntity.ok(jwtResponse);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh JWT access token", description = "Uses a valid Refresh Token to rotate access and refresh tokens.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tokens rotated successfully"),
            @ApiResponse(responseCode = "400", description = "Refresh token expired or not found")
    })
    public ResponseEntity<TokenRefreshResponseDto> refreshToken(@Valid @RequestBody TokenRefreshRequestDto refreshRequest) {
        log.debug("REST request to refresh token");
        TokenRefreshResponseDto refreshResponse = authService.refreshToken(refreshRequest);
        return ResponseEntity.ok(refreshResponse);
    }

    @PostMapping("/logout")
    @Operation(summary = "Invalidate user session", description = "Deletes current active refresh tokens associated with the logged-in user.")
    @ApiResponse(responseCode = "200", description = "Logout successful")
    public ResponseEntity<Map<String, String>> logoutUser(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        if (userPrincipal != null) {
            log.info("REST request to logout user: {}", userPrincipal.getUsername());
            authService.logoutUser(userPrincipal.getId());
        }
        Map<String, String> response = new HashMap<>();
        response.put("message", "Logout successful");
        return ResponseEntity.ok(response);
    }
}
