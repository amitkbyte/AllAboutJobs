package com.amitkbyte.job_application_tracker.discovery.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "discovered_jobs", uniqueConstraints = @UniqueConstraint(name = "uk_discovered_jobs_user_external", columnNames = {"user_id", "external_id"}), indexes = @Index(name = "idx_discovered_jobs_user_date", columnList = "user_id, posted_at"))
public class DiscoveredJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "external_id", nullable = false, length = 220)
    private String externalId;
    @Column(name = "board_key", nullable = false, length = 120)
    private String boardKey;
    @Column(nullable = false, length = 40)
    private String source;
    @Column(nullable = false, length = 160)
    private String company;
    @Column(nullable = false, length = 180)
    private String role;
    @Column(nullable = false, length = 180)
    private String location;
    @Column(name = "source_url", nullable = false, length = 2048)
    private String sourceUrl;
    @Column(name = "posted_at")
    private Instant postedAt;
    @Column(nullable = false)
    private Integer matchScore;
    @Column(length = 4000)
    private String summary;
    @Column(name = "discovered_at", nullable = false, updatable = false)
    private Instant discoveredAt;

    protected DiscoveredJob() {}
    public DiscoveredJob(Long userId, String externalId, String boardKey, String source, String company, String role, String location, String sourceUrl, Instant postedAt, int matchScore, String summary) {
        this.userId = userId; this.externalId = externalId; this.boardKey = boardKey; this.source = source; this.company = company; this.role = role; this.location = location; this.sourceUrl = sourceUrl; this.postedAt = postedAt; this.matchScore = matchScore; this.summary = summary; this.discoveredAt = Instant.now();
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getExternalId() { return externalId; }
    public String getBoardKey() { return boardKey; }
    public String getSource() { return source; }
    public String getCompany() { return company; }
    public String getRole() { return role; }
    public String getLocation() { return location; }
    public String getSourceUrl() { return sourceUrl; }
    public Instant getPostedAt() { return postedAt; }
    public Integer getMatchScore() { return matchScore; }
    public String getSummary() { return summary; }
    public Instant getDiscoveredAt() { return discoveredAt; }
}
