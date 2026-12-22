package com.amitkbyte.job_application_tracker.resume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "resume_versions", indexes = @Index(name = "idx_resume_versions_user_uploaded", columnList = "user_id, uploaded_at"))
public class ResumeVersion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(nullable = false, length = 255)
    private String originalName;
    @Column(nullable = false, length = 80)
    private String contentType;
    @Column(nullable = false, length = 500)
    private String storagePath;
    @Column(nullable = false)
    private Long sizeBytes;
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    protected ResumeVersion() {}
    public ResumeVersion(Long userId, String originalName, String contentType, String storagePath, long sizeBytes) {
        this.userId = userId; this.originalName = originalName; this.contentType = contentType;
        this.storagePath = storagePath; this.sizeBytes = sizeBytes; this.uploadedAt = Instant.now();
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getOriginalName() { return originalName; }
    public String getContentType() { return contentType; }
    public String getStoragePath() { return storagePath; }
    public Long getSizeBytes() { return sizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
