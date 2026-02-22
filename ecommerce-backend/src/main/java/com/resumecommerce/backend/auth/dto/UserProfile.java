package com.resumecommerce.backend.auth.dto;

import com.resumecommerce.backend.auth.UserRole;
import java.util.UUID;

public record UserProfile(
        UUID id,
        String email,
        UserRole role) {
}
