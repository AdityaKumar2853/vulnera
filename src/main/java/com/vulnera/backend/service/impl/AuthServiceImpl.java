package com.vulnera.backend.service.impl;

import com.vulnera.backend.dto.*;
import com.vulnera.backend.entity.RefreshToken;
import com.vulnera.backend.entity.Role;
import com.vulnera.backend.entity.User;
import com.vulnera.backend.exception.BadRequestException;
import com.vulnera.backend.exception.ResourceNotFoundException;
import com.vulnera.backend.repository.RefreshTokenRepository;
import com.vulnera.backend.repository.UserRepository;
import com.vulnera.backend.security.JwtUtils;
import com.vulnera.backend.security.UserPrincipal;
import com.vulnera.backend.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder encoder;
    private final JwtUtils jwtUtils;
    private final long refreshExpirationMs;

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder encoder,
            JwtUtils jwtUtils,
            @Value("${vulnera.jwt.refreshExpirationMs}") long refreshExpirationMs) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.encoder = encoder;
        this.jwtUtils = jwtUtils;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    @Override
    public void registerUser(RegisterRequestDto registerRequest) {
        log.info("Attempting to register user: {}", registerRequest.getUsername());

        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new BadRequestException("Username is already taken");
        }

        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new BadRequestException("Email is already in use");
        }

        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setPassword(encoder.encode(registerRequest.getPassword()));

        Set<Role> roles = new HashSet<>();
        Set<String> strRoles = registerRequest.getRoles();

        if (strRoles == null || strRoles.isEmpty()) {
            roles.add(Role.ROLE_USER);
        } else {
            strRoles.forEach(role -> {
                switch (role.toUpperCase()) {
                    case "ADMIN":
                        roles.add(Role.ROLE_ADMIN);
                        break;
                    default:
                        roles.add(Role.ROLE_USER);
                }
            });
        }

        user.setRoles(roles);
        userRepository.save(user);
        log.info("User registered successfully: {}", user.getUsername());
    }

    @Override
    public JwtResponseDto authenticateUser(LoginRequestDto loginRequest) {
        log.info("Attempting to authenticate user: {}", loginRequest.getUsername());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserPrincipal userDetails = (UserPrincipal) authentication.getPrincipal();

        String jwt = jwtUtils.generateJwtToken(userDetails);
        String refreshToken = createRefreshToken(userDetails.getId()).getToken();

        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return new JwtResponseDto(jwt, refreshToken, userDetails.getId(), userDetails.getUsername(), userDetails.getEmail(), roles);
    }

    @Override
    public TokenRefreshResponseDto refreshToken(TokenRefreshRequestDto refreshRequest) {
        String requestToken = refreshRequest.getRefreshToken();
        log.debug("Attempting to refresh access token using refresh token");

        return refreshTokenRepository.findByToken(requestToken)
                .map(this::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    UserPrincipal userPrincipal = UserPrincipal.create(user);
                    String token = jwtUtils.generateJwtToken(userPrincipal);
                    
                    String newRefreshTokenStr = UUID.randomUUID().toString();
                    RefreshToken tokenEntity = refreshTokenRepository.findByToken(requestToken).get();
                    tokenEntity.setToken(newRefreshTokenStr);
                    tokenEntity.setExpiryDate(Instant.now().plusMillis(refreshExpirationMs));
                    refreshTokenRepository.save(tokenEntity);

                    return new TokenRefreshResponseDto(token, newRefreshTokenStr);
                })
                .orElseThrow(() -> new BadRequestException("Refresh token is not in database"));
    }

    @Override
    public void logoutUser(UUID userId) {
        log.info("Logging out user ID: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        refreshTokenRepository.deleteByUser(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponseDto getUserProfile(UserPrincipal userPrincipal) {
        log.debug("Fetching user profile for user: {}", userPrincipal.getUsername());
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<String> roles = user.getRoles().stream()
                .map(Role::name)
                .collect(Collectors.toList());

        return new UserProfileResponseDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                roles,
                user.getCreatedAt()
        );
    }

    private RefreshToken createRefreshToken(UUID userId) {
        User user = userRepository.findById(userId).get();
        refreshTokenRepository.deleteByUser(user);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshExpirationMs));
        refreshToken.setToken(UUID.randomUUID().toString());

        return refreshTokenRepository.save(refreshToken);
    }

    private RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().compareTo(Instant.now()) < 0) {
            refreshTokenRepository.delete(token);
            throw new BadRequestException("Refresh token was expired. Please make a new signin request");
        }
        return token;
    }
}
