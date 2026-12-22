package com.amitkbyte.job_application_tracker.auth.controller;

import com.amitkbyte.job_application_tracker.auth.dto.AuthDtos;
import com.amitkbyte.job_application_tracker.auth.entity.AppUser;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.auth.service.AuthService;
import com.amitkbyte.job_application_tracker.auth.service.JwtService;
import com.amitkbyte.job_application_tracker.auth.service.TokenRevocationService;

import static com.amitkbyte.job_application_tracker.auth.dto.AuthDtos.*;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private final AuthService authService;
    private final AppUserRepository users;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenRevocationService revocationService;

    public AuthController(AuthService authService, AppUserRepository users, AuthenticationManager authenticationManager, JwtService jwtService, TokenRevocationService revocationService) {
        this.authService = authService;
        this.users = users;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.revocationService = revocationService;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest body) {
        log.info("auth.signup.started passwordPresent={} profileFields=2", body.password() != null);
        AppUser user = authService.signup(body);
        log.info("auth.signup.completed userId={}", user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse(user));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest body) {
        String email = AuthService.normalizeEmail(body.email());
        log.info("auth.login.started");
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, body.password()));
        AppUser user = users.findByEmail(email).orElseThrow();
        log.info("auth.login.completed userId={}", user.getId());
        return authResponse(user);
    }

    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        AppUser user = users.findByEmail(authentication.getName()).orElseThrow();
        return CurrentUserResponse.from(user);
    }

    @PutMapping("/me")
    public AuthResponse updateProfile(@Valid @RequestBody UpdateProfileRequest body, Authentication authentication) {
        log.info("auth.profile_update.started emailChangeRequested={} optionalFieldsPresent={}",
            !AuthService.normalizeEmail(body.email()).equals(authentication.getName()),
            (body.location() == null ? 0 : 1) + (body.preferredRoles() == null ? 0 : 1)
                + (body.workPreference() == null ? 0 : 1) + (body.experienceLevel() == null ? 0 : 1));
        AppUser user = authService.updateProfile(authentication.getName(), body);
        log.info("auth.profile_update.completed userId={}", user.getId());
        return authResponse(user);
    }

    @PostMapping("/logout")
    public MessageResponse logout(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            revocationService.revoke(jwtService.parse(authorization.substring(7)));
            log.info("auth.logout.token_revoked");
        }
        return new MessageResponse("Signed out");
    }

    private AuthResponse authResponse(AppUser user) {
        return AuthResponse.from(user, jwtService.createToken(user), jwtService.getExpirationSeconds());
    }
}
