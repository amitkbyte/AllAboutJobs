package com.amitkbyte.job_application_tracker.application.dto;

import com.amitkbyte.job_application_tracker.application.entity.JobApplication;
import com.amitkbyte.job_application_tracker.application.entity.ApplicationActivity;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record CreateRequest(
        @NotBlank @Size(max = 160) String company,
        @NotBlank @Size(max = 180) String role,
        @Size(max = 60) String jobType,
        @Size(max = 180) String location,
        @Size(max = 2048) String sourceUrl,
        @Pattern(regexp = "(?i)Saved|Applied|Interview|Offer|Rejected") String status,
        @Min(0) @Max(100) Integer matchScore,
        @Size(max = 4000) String notes
    ) {}

    public record UpdateRequest(
        @NotBlank @Size(max = 160) String company,
        @NotBlank @Size(max = 180) String role,
        @Size(max = 60) String jobType,
        @Size(max = 180) String location,
        @Size(max = 2048) String sourceUrl,
        @NotBlank @Pattern(regexp = "(?i)Saved|Applied|Interview|Offer|Rejected") String status,
        @Min(0) @Max(100) Integer matchScore,
        @Size(max = 4000) String notes
    ) {}

    public record StatusRequest(
        @NotBlank @Pattern(regexp = "(?i)Saved|Applied|Interview|Offer|Rejected") String status
    ) {}

    public record ApplicationResponse(Long id, String company, String role, String jobType,
            String location, String sourceUrl, String status, Integer matchScore, String notes, Instant createdAt) {
        public static ApplicationResponse from(JobApplication application) {
            return new ApplicationResponse(application.getId(), application.getCompany(), application.getRole(),
                application.getJobType(), application.getLocation(), application.getSourceUrl(),
                application.getStatus(), application.getMatchScore(), application.getNotes(), application.getCreatedAt());
        }
    }

    public record ActivityResponse(Long id, Long applicationId, String action, String company, String role, String details,
                                   Instant createdAt) {
        public static ActivityResponse from(ApplicationActivity activity) {
            return new ActivityResponse(activity.getId(), activity.getApplicationId(), activity.getAction(),
                activity.getCompany(), activity.getRole(), activity.getDetails(), activity.getCreatedAt());
        }
    }
}
