package com.amitkbyte.job_application_tracker.ats.controller;

import com.amitkbyte.job_application_tracker.ats.dto.AtsDtos.MatchRequest;
import com.amitkbyte.job_application_tracker.ats.dto.AtsDtos.ReportResponse;
import com.amitkbyte.job_application_tracker.ats.service.AtsMatchService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ats/reports")
public class AtsController {
    private final AtsMatchService service;
    public AtsController(AtsMatchService service) { this.service = service; }
    @GetMapping
    public List<ReportResponse> history(Authentication authentication) { return service.history(authentication); }
    @GetMapping("/{id}")
    public ReportResponse get(@PathVariable Long id, Authentication authentication) { return service.get(id, authentication); }
    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public ReportResponse match(@Valid @RequestBody MatchRequest request, Authentication authentication) { return service.match(request, authentication); }
}
