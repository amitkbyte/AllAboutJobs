package com.amitkbyte.job_application_tracker.ats.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "ats_reports", indexes = @Index(name = "idx_ats_reports_user_created", columnList = "user_id, created_at"))
public class AtsReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "resume_version_id", nullable = false)
    private Long resumeVersionId;
    @Column(nullable = false, length = 255)
    private String resumeName;
    @Column(length = 255)
    private String jobTitle;
    @Column(length = 2048)
    private String jobUrl;
    @Column(nullable = false)
    private Integer matchScore;
    @Column(nullable = false)
    private Integer keywordCoverage;
    @Lob @Column(nullable = false)
    private String matchedKeywords;
    @Lob @Column(nullable = false)
    private String missingKeywords;
    @Lob @Column(nullable = false)
    private String strengths;
    @Lob @Column(nullable = false)
    private String recommendations;
    @Lob @Column(nullable = false)
    private String summary;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AtsReport() {}
    public AtsReport(Long userId, Long resumeVersionId, String resumeName, String jobTitle, String jobUrl,
            Integer matchScore, Integer keywordCoverage, String matchedKeywords, String missingKeywords,
            String strengths, String recommendations, String summary) {
        this.userId = userId; this.resumeVersionId = resumeVersionId; this.resumeName = resumeName;
        this.jobTitle = jobTitle; this.jobUrl = jobUrl; this.matchScore = matchScore;
        this.keywordCoverage = keywordCoverage; this.matchedKeywords = matchedKeywords;
        this.missingKeywords = missingKeywords; this.strengths = strengths;
        this.recommendations = recommendations; this.summary = summary; this.createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getResumeVersionId() { return resumeVersionId; }
    public String getResumeName() { return resumeName; }
    public String getJobTitle() { return jobTitle; }
    public String getJobUrl() { return jobUrl; }
    public Integer getMatchScore() { return matchScore; }
    public Integer getKeywordCoverage() { return keywordCoverage; }
    public String getMatchedKeywords() { return matchedKeywords; }
    public String getMissingKeywords() { return missingKeywords; }
    public String getStrengths() { return strengths; }
    public String getRecommendations() { return recommendations; }
    public String getSummary() { return summary; }
    public Instant getCreatedAt() { return createdAt; }
}
