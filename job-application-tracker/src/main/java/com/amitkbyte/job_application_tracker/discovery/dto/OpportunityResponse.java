package com.amitkbyte.job_application_tracker.discovery.dto;

import com.amitkbyte.job_application_tracker.discovery.entity.DiscoveredJob;
import java.time.Instant;

public record OpportunityResponse(String id, String source, String company, String role, String location,
                                  String sourceUrl, Instant postedAt, int matchScore, String summary) {
    public static OpportunityResponse from(DiscoveredJob job) {
        return new OpportunityResponse(job.getExternalId(), job.getSource(), job.getCompany(), job.getRole(), job.getLocation(), job.getSourceUrl(), job.getPostedAt(), job.getMatchScore(), job.getSummary());
    }
}
