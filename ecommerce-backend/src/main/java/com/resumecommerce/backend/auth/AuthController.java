package com.resumecommerce.backend.auth;

import com.resumecommerce.backend.auth.dto.AuthResponse;
import com.resumecommerce.backend.auth.dto.LoginRequest;
import com.resumecommerce.backend.auth.dto.RegisterRequest;
import com.resumecommerce.backend.auth.dto.UserProfile;
import com.resumecommerce.backend.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register user account")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Login user and return JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public UserProfile me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.me(principal);
    }
}
