package com.amitkbyte.job_application_tracker.auth.service;

import com.amitkbyte.job_application_tracker.auth.dto.AuthDtos;
import com.amitkbyte.job_application_tracker.auth.entity.AppUser;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AppUser signup(AuthDtos.SignupRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        return users.save(new AppUser(request.fullName().trim(), email, passwordEncoder.encode(request.password())));
    }

    @Transactional
    public AppUser updateProfile(String currentEmail, AuthDtos.UpdateProfileRequest request) {
        AppUser user = users.findByEmail(currentEmail).orElseThrow();
        String email = normalizeEmail(request.email());
        if (!email.equals(user.getEmail()) && users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        user.updateProfile(request.fullName().trim(), email, clean(request.location()), clean(request.preferredRoles()), clean(request.preferredCompanies()),
            clean(request.workPreference()), clean(request.experienceLevel()));
        return users.save(user);
    }

    private static String clean(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public static class EmailAlreadyRegisteredException extends RuntimeException {}
}
