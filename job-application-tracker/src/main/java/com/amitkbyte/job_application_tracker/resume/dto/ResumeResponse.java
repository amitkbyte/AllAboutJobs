package com.amitkbyte.job_application_tracker.resume.dto;

import com.amitkbyte.job_application_tracker.resume.entity.ResumeVersion;
import java.time.Instant;

public record ResumeResponse(Long id, String originalName, String contentType, Long sizeBytes, Instant uploadedAt) {
    public static ResumeResponse from(ResumeVersion resume) {
        return new ResumeResponse(resume.getId(), resume.getOriginalName(), resume.getContentType(), resume.getSizeBytes(), resume.getUploadedAt());
    }
}
