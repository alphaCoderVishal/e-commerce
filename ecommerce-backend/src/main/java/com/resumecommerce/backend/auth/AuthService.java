package com.resumecommerce.backend.auth;

import com.resumecommerce.backend.auth.dto.AuthResponse;
import com.resumecommerce.backend.auth.dto.LoginRequest;
import com.resumecommerce.backend.auth.dto.RegisterRequest;
import com.resumecommerce.backend.auth.dto.UserProfile;
import com.resumecommerce.backend.common.exception.BusinessException;
import com.resumecommerce.backend.common.security.JwtService;
import com.resumecommerce.backend.common.security.UserPrincipal;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Email already exists", HttpStatus.CONFLICT);
        }

        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(parseRole(request.role()));

        UserEntity saved = userRepository.save(user);
        UserPrincipal principal = UserPrincipal.fromUser(saved);
        JwtService.TokenResult tokenResult = jwtService.generateToken(principal);

        return new AuthResponse(
                tokenResult.token(),
                "Bearer",
                tokenResult.expiresAt(),
                new UserProfile(saved.getId(), saved.getEmail(), saved.getRole())
        );
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        UserEntity user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new BusinessException("Invalid credentials", HttpStatus.UNAUTHORIZED));

        UserPrincipal principal = UserPrincipal.fromUser(user);
        JwtService.TokenResult tokenResult = jwtService.generateToken(principal);

        return new AuthResponse(
                tokenResult.token(),
                "Bearer",
                tokenResult.expiresAt(),
                new UserProfile(user.getId(), user.getEmail(), user.getRole())
        );
    }

    public UserProfile me(UserPrincipal principal) {
        return userRepository.findByEmailIgnoreCase(principal.getUsername())
                .map(user -> new UserProfile(user.getId(), user.getEmail(), user.getRole()))
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.NOT_FOUND));
    }

    private UserRole parseRole(String role) {
        if (role == null || role.isBlank()) {
            return UserRole.USER;
        }

        return switch (role.trim().toUpperCase(Locale.ROOT)) {
            case "ADMIN" -> UserRole.ADMIN;
            case "USER" -> UserRole.USER;
            default -> throw new BusinessException("Invalid role", HttpStatus.BAD_REQUEST);
        };
    }
}
