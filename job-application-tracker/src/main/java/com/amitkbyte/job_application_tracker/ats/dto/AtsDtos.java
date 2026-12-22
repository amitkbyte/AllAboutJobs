package com.amitkbyte.job_application_tracker.ats.dto;

import com.amitkbyte.job_application_tracker.ats.entity.AtsReport;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

public final class AtsDtos {
    private AtsDtos() {}
    public record MatchRequest(@NotNull Long resumeVersionId, @Size(max = 2048) String jobUrl,
            @Size(max = 50000) String jobDescription, @Size(max = 255) String jobTitle) {}
    public record ReportResponse(Long id, Long resumeVersionId, String resumeName, String jobTitle, String jobUrl,
            Integer matchScore, Integer keywordCoverage, List<String> matchedKeywords, List<String> missingKeywords,
            List<String> strengths, List<String> recommendations, String summary, Instant createdAt) {
        public static ReportResponse from(AtsReport report) {
            return new ReportResponse(report.getId(), report.getResumeVersionId(), report.getResumeName(), report.getJobTitle(),
                report.getJobUrl(), report.getMatchScore(), report.getKeywordCoverage(), split(report.getMatchedKeywords()),
                split(report.getMissingKeywords()), split(report.getStrengths()), split(report.getRecommendations()),
                report.getSummary(), report.getCreatedAt());
        }
        private static List<String> split(String value) { return value == null || value.isBlank() ? List.of() : Arrays.asList(value.split("\\n", -1)); }
    }
}
