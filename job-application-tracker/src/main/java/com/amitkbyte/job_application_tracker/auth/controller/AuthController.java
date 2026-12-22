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

@RestController
@RequestMapping("/api/auth")
public class AuthController {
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
        AppUser user = authService.signup(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse(user));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest body) {
        String email = AuthService.normalizeEmail(body.email());
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, body.password()));
        AppUser user = users.findByEmail(email).orElseThrow();
        return authResponse(user);
    }

    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        AppUser user = users.findByEmail(authentication.getName()).orElseThrow();
        return CurrentUserResponse.from(user);
    }

    @PutMapping("/me")
    public AuthResponse updateProfile(@Valid @RequestBody UpdateProfileRequest body, Authentication authentication) {
        AppUser user = authService.updateProfile(authentication.getName(), body);
        return authResponse(user);
    }

    @PostMapping("/logout")
    public MessageResponse logout(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            revocationService.revoke(jwtService.parse(authorization.substring(7)));
        }
        return new MessageResponse("Signed out");
    }

    private AuthResponse authResponse(AppUser user) {
        return AuthResponse.from(user, jwtService.createToken(user), jwtService.getExpirationSeconds());
    }
}
