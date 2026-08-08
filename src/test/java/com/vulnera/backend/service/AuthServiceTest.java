package com.vulnera.backend.service;

import com.vulnera.backend.dto.RegisterRequestDto;
import com.vulnera.backend.entity.User;
import com.vulnera.backend.exception.BadRequestException;
import com.vulnera.backend.repository.RefreshTokenRepository;
import com.vulnera.backend.repository.UserRepository;
import com.vulnera.backend.security.JwtUtils;
import com.vulnera.backend.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtUtils jwtUtils;

    private AuthService authService;

    @BeforeEach
    public void setup() {
        authService = new AuthServiceImpl(
                authenticationManager,
                userRepository,
                refreshTokenRepository,
                encoder,
                jwtUtils,
                86400000L
        );
    }

    @Test
    public void registerUser_Success() {
        RegisterRequestDto request = new RegisterRequestDto();
        request.setUsername("testuser");
        request.setEmail("test@vulnera.com");
        request.setPassword("password123");
        Set<String> roles = new HashSet<>();
        roles.add("USER");
        request.setRoles(roles);

        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@vulnera.com")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("encryptedPassword");

        authService.registerUser(request);

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    public void registerUser_DuplicateUsername_ThrowsBadRequestException() {
        RegisterRequestDto request = new RegisterRequestDto();
        request.setUsername("testuser");
        request.setEmail("test@vulnera.com");
        request.setPassword("password123");

        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.registerUser(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void registerUser_DuplicateEmail_ThrowsBadRequestException() {
        RegisterRequestDto request = new RegisterRequestDto();
        request.setUsername("testuser");
        request.setEmail("test@vulnera.com");
        request.setPassword("password123");

        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@vulnera.com")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.registerUser(request));
        verify(userRepository, never()).save(any(User.class));
    }
}
