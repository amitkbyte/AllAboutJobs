package com.amitkbyte.job_application_tracker.application.controller;

import com.amitkbyte.job_application_tracker.application.dto.ApplicationDtos;
import com.amitkbyte.job_application_tracker.application.entity.JobApplication;
import com.amitkbyte.job_application_tracker.application.entity.ApplicationActivity;
import com.amitkbyte.job_application_tracker.application.repository.ApplicationActivityRepository;
import com.amitkbyte.job_application_tracker.application.repository.JobApplicationRepository;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.auth.service.AuthService;

import static com.amitkbyte.job_application_tracker.application.dto.ApplicationDtos.*;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/applications")
public class JobApplicationController {
    private static final Logger log = LoggerFactory.getLogger(JobApplicationController.class);
    private final AppUserRepository users;
    private final JobApplicationRepository applications;
    private final ApplicationActivityRepository activity;

    public JobApplicationController(AppUserRepository users, JobApplicationRepository applications,
            ApplicationActivityRepository activity) {
        this.users = users;
        this.applications = applications;
        this.activity = activity;
    }

    @GetMapping
    public List<ApplicationResponse> list(Authentication authentication) {
        Long userId = currentUserId(authentication);
        List<ApplicationResponse> result = applications.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(ApplicationResponse::from).toList();
        log.info("application.list.completed userId={} resultCount={}", userId, result.size());
        return result;
    }

    @GetMapping("/activity")
    public List<ActivityResponse> activity(Authentication authentication) {
        return this.activity.findTop20ByUserIdOrderByCreatedAtDesc(currentUserId(authentication)).stream()
            .map(ActivityResponse::from).toList();
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse create(@Valid @RequestBody CreateRequest request, Authentication authentication) {
        JobApplication application = new JobApplication(currentUserId(authentication), request.company().trim(),
            request.role().trim(), defaultValue(request.jobType(), "Full-time"), defaultValue(request.location(), "Not specified"),
            blankToNull(request.sourceUrl()), defaultValue(request.status(), "Applied"),
            request.matchScore() == null ? 80 : request.matchScore(), blankToNull(request.notes()));
        JobApplication saved = applications.save(application);
        record(saved, "ADDED");
        log.info("application.create.completed userId={} applicationId={} status={}", saved.getUserId(), saved.getId(), saved.getStatus());
        return ApplicationResponse.from(saved);
    }

    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request,
            Authentication authentication) {
        JobApplication application = applications.findByIdAndUserId(id, currentUserId(authentication))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        String status = request.status().substring(0, 1).toUpperCase() + request.status().substring(1).toLowerCase();
        application.updateStatus(status);
        JobApplication saved = applications.save(application);
        record(saved, "UPDATED", "Status changed to " + status);
        log.info("application.status_update.completed userId={} applicationId={} newStatus={}", saved.getUserId(), saved.getId(), status);
        return ApplicationResponse.from(saved);
    }


    @GetMapping("/{id}")
    public ApplicationResponse get(@PathVariable Long id, Authentication authentication) {
        return ApplicationResponse.from(findOwned(id, authentication));
    }

    @org.springframework.web.bind.annotation.PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable Long id, @Valid @RequestBody UpdateRequest request,
            Authentication authentication) {
        JobApplication application = findOwned(id, authentication);
        java.util.List<String> changed = new java.util.ArrayList<>();
        addIfChanged(changed, "company", application.getCompany(), request.company().trim());
        addIfChanged(changed, "role", application.getRole(), request.role().trim());
        addIfChanged(changed, "job type", application.getJobType(), defaultValue(request.jobType(), "Full-time"));
        addIfChanged(changed, "location", application.getLocation(), defaultValue(request.location(), "Not specified"));
        addIfChanged(changed, "source URL", application.getSourceUrl(), blankToNull(request.sourceUrl()));
        String updatedStatus = request.status().substring(0, 1).toUpperCase() + request.status().substring(1).toLowerCase();
        addIfChanged(changed, "status", application.getStatus(), updatedStatus);
        addIfChanged(changed, "match score", application.getMatchScore(), request.matchScore() == null ? 80 : request.matchScore());
        addIfChanged(changed, "notes", application.getNotes(), blankToNull(request.notes()));
        application.updateDetails(request.company().trim(), request.role().trim(),
            defaultValue(request.jobType(), "Full-time"), defaultValue(request.location(), "Not specified"),
            blankToNull(request.sourceUrl()), updatedStatus,
            request.matchScore() == null ? 80 : request.matchScore(), blankToNull(request.notes()));
        JobApplication saved = applications.save(application);
        if (!changed.isEmpty()) record(saved, "UPDATED", "Updated " + String.join(", ", changed));
        log.info("application.update.completed userId={} applicationId={} changedFields={}", saved.getUserId(), saved.getId(), changed);
        return ApplicationResponse.from(saved);
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        JobApplication application = findOwned(id, authentication);
        record(application, "DELETED", "Application deleted");
        applications.delete(application);
        log.info("application.delete.completed userId={} applicationId={}", application.getUserId(), application.getId());
    }

    private JobApplication findOwned(Long id, Authentication authentication) {
        return applications.findByIdAndUserId(id, currentUserId(authentication))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
    }

    private Long currentUserId(Authentication authentication) {
        return users.findByEmail(AuthService.normalizeEmail(authentication.getName()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User no longer exists"))
            .getId();
    }

    private void record(JobApplication application, String action) {
        String details = switch (action) {
            case "ADDED" -> "Application added";
            case "DELETED" -> "Application deleted";
            default -> "Application updated";
        };
        record(application, action, details);
    }

    private void record(JobApplication application, String action, String details) {
        activity.save(new ApplicationActivity(application.getUserId(), application.getId(), action,
            application.getCompany(), application.getRole(), details));
    }

    private static void addIfChanged(java.util.List<String> changed, String label, Object before, Object after) {
        if (!java.util.Objects.equals(before, after)) changed.add(label);
    }

    private static String defaultValue(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
