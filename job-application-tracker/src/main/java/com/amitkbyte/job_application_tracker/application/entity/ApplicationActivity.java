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
@Table(name = "application_activity", indexes = @Index(name = "idx_application_activity_user_created", columnList = "user_id, created_at"))
public class ApplicationActivity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "application_id")
    private Long applicationId;
    @Column(nullable = false, length = 20)
    private String action;
    @Column(nullable = false, length = 160)
    private String company;
    @Column(nullable = false, length = 180)
    private String role;
    @Column(length = 500)
    private String details;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ApplicationActivity() {}

    public ApplicationActivity(Long userId, Long applicationId, String action, String company, String role, String details) {
        this.userId = userId;
        this.applicationId = applicationId;
        this.action = action;
        this.company = company;
        this.role = role;
        this.details = details;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getApplicationId() { return applicationId; }
    public String getAction() { return action; }
    public String getCompany() { return company; }
    public String getRole() { return role; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}
