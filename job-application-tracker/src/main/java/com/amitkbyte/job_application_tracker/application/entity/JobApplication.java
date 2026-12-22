package com.amitkbyte.job_application_tracker.application.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "job_applications", indexes = @Index(name = "idx_job_applications_user_created", columnList = "user_id, created_at"))
public class JobApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 160)
    private String company;

    @Column(nullable = false, length = 180)
    private String role;

    @Column(nullable = false, length = 60)
    private String jobType;

    @Column(nullable = false, length = 180)
    private String location;

    @Column(length = 2048)
    private String sourceUrl;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(nullable = false)
    private Integer matchScore;

    @Column(length = 4000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected JobApplication() {}

    public JobApplication(Long userId, String company, String role, String jobType, String location,
            String sourceUrl, String status, Integer matchScore, String notes) {
        this.userId = userId;
        this.company = company;
        this.role = role;
        this.jobType = jobType;
        this.location = location;
        this.sourceUrl = sourceUrl;
        this.status = status;
        this.matchScore = matchScore;
        this.notes = notes;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getCompany() { return company; }
    public String getRole() { return role; }
    public String getJobType() { return jobType; }
    public String getLocation() { return location; }
    public String getSourceUrl() { return sourceUrl; }
    public String getStatus() { return status; }
    public Integer getMatchScore() { return matchScore; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateStatus(String status) { this.status = status; }

    public void updateDetails(String company, String role, String jobType, String location, String sourceUrl,
            String status, Integer matchScore, String notes) {
        this.company = company;
        this.role = role;
        this.jobType = jobType;
        this.location = location;
        this.sourceUrl = sourceUrl;
        this.status = status;
        this.matchScore = matchScore;
        this.notes = notes;
    }
}
