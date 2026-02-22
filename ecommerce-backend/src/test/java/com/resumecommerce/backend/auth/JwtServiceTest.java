package com.resumecommerce.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.resumecommerce.backend.common.security.JwtProperties;
import com.resumecommerce.backend.common.security.JwtService;
import com.resumecommerce.backend.common.security.UserPrincipal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setIssuer("test");
        properties.setSecret("12345678901234567890123456789012345678901234567890");
        properties.setAccessTokenMinutes(30);
        jwtService = new JwtService(properties);
    }

    @Test
    void shouldGenerateAndValidateToken() {
        UserPrincipal principal = new UserPrincipal(UUID.randomUUID(), "demo@example.com", "hashed", "USER");

        JwtService.TokenResult token = jwtService.generateToken(principal);

        assertThat(token.token()).isNotBlank();
        assertThat(jwtService.extractEmail(token.token())).isEqualTo("demo@example.com");
        assertThat(jwtService.extractRole(token.token())).isEqualTo("USER");
        assertThat(jwtService.isTokenValid(token.token(), principal)).isTrue();
    }
}
