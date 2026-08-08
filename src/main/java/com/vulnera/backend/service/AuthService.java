package com.vulnera.backend.service;

import com.vulnera.backend.dto.*;
import com.vulnera.backend.security.UserPrincipal;

import java.util.UUID;

public interface AuthService {
    void registerUser(RegisterRequestDto registerRequest);
    JwtResponseDto authenticateUser(LoginRequestDto loginRequest);
    TokenRefreshResponseDto refreshToken(TokenRefreshRequestDto refreshRequest);
    void logoutUser(UUID userId);
    UserProfileResponseDto getUserProfile(UserPrincipal userPrincipal);
}
