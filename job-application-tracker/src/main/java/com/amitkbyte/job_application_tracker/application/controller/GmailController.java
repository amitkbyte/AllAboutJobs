package com.amitkbyte.job_application_tracker.application.controller;

import com.amitkbyte.job_application_tracker.application.service.GmailIntegrationService;
import com.amitkbyte.job_application_tracker.application.dto.GmailDtos.JobLeadResponse;
import com.amitkbyte.job_application_tracker.application.dto.GmailDtos.SyncResponse;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.auth.service.AuthService;
import java.net.URI;
import java.util.Map;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/gmail")
public class GmailController {
    private static final Logger log = LoggerFactory.getLogger(GmailController.class);
    private final GmailIntegrationService gmail;
    private final AppUserRepository users;
    @Value("${app.gmail.frontend-url:http://localhost:5173}") private String frontendUrl;

    public GmailController(GmailIntegrationService gmail, AppUserRepository users) {
        this.gmail = gmail;
        this.users = users;
    }

    @GetMapping("/connect")
    public Map<String, String> connect(Authentication authentication) {
        return Map.of("authorizationUrl", gmail.authorizationUrl(currentUserId(authentication)));
    }

    @GetMapping("/status")
    public Map<String, Boolean> status(Authentication authentication) {
        return Map.of("connected", gmail.isConnected(currentUserId(authentication)));
    }

    @GetMapping("/discovered")
    public List<JobLeadResponse> discovered(Authentication authentication) {
        return gmail.discovered(currentUserId(authentication));
    }

    @PostMapping("/sync")
    public SyncResponse sync(Authentication authentication) {
        try {
            return gmail.sync(currentUserId(authentication));
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    @DeleteMapping("/connection")
    public ResponseEntity<Void> disconnect(Authentication authentication) {
        Long userId = currentUserId(authentication);
        log.info("gmail.disconnect.started userId={}", userId);
        gmail.disconnect(userId);
        log.info("gmail.disconnect.completed userId={}", userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
            @RequestParam(required = false) String state, @RequestParam(required = false) String error) {
        String result = "connected";
        if (error != null || code == null || state == null) result = "error";
        else {
            try { gmail.completeAuthorization(code, state); }
            catch (RuntimeException exception) {
                result = "error";
                log.warn("gmail.callback.failed errorType={}", exception.getClass().getSimpleName());
            }
        }
        log.info("gmail.callback.completed outcome={}", result);
        URI redirect = UriComponentsBuilder.fromUriString(frontendUrl).queryParam("gmail", result).build().encode().toUri();
        return ResponseEntity.status(HttpStatus.FOUND).location(redirect).build();
    }

    private Long currentUserId(Authentication authentication) {
        return users.findByEmail(AuthService.normalizeEmail(authentication.getName()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User no longer exists")).getId();
    }
}
