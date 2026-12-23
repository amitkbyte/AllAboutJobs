package com.amitkbyte.job_application_tracker.discovery.controller;

import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.discovery.dto.OpportunityResponse;
import com.amitkbyte.job_application_tracker.discovery.service.OpportunityDiscoveryService;
import java.util.List;
import java.time.Instant;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/discovery/jobs")
public class OpportunityDiscoveryController {
    private final AppUserRepository users;
    private final OpportunityDiscoveryService discovery;
    public OpportunityDiscoveryController(AppUserRepository users, OpportunityDiscoveryService discovery) { this.users = users; this.discovery = discovery; }
    @GetMapping
    public List<OpportunityResponse> jobs(Authentication authentication,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean refresh,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String search,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String location,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String source,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer minMatch,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Instant from,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Instant to,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "date") String sort) {
        return discovery.discover(users.findByEmail(authentication.getName()).orElseThrow().getId(), refresh,
            search, location, source, minMatch, from, to, sort);
    }
}
