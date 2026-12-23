package com.amitkbyte.job_application_tracker.auth.dto;

import com.amitkbyte.job_application_tracker.auth.entity.AppUser;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record SignupRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password
    ) {}

    public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 1, max = 72) String password
    ) {}

    public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 180) String location,
        @Size(max = 500) String preferredRoles,
        @Size(max = 1200) String preferredCompanies,
        @Size(max = 80) String workPreference,
        @Size(max = 80) String experienceLevel
    ) {}

    public record UserResponse(Long id, String fullName, String email, String location, String preferredRoles, String preferredCompanies,
                               String workPreference, String experienceLevel, Instant createdAt) {
        public static UserResponse from(AppUser user) {
            return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getLocation(),
                user.getPreferredRoles(), user.getPreferredCompanies(), user.getWorkPreference(), user.getExperienceLevel(), user.getCreatedAt());
        }
    }

    public record CurrentUserResponse(UserResponse user) {
        public static CurrentUserResponse from(AppUser user) { return new CurrentUserResponse(UserResponse.from(user)); }
    }

    public record AuthResponse(UserResponse user, String accessToken, String tokenType, long expiresIn) {
        public static AuthResponse from(AppUser user, String accessToken, long expiresIn) {
            return new AuthResponse(UserResponse.from(user), accessToken, "Bearer", expiresIn);
        }
    }

    public record MessageResponse(String message) {}
}
