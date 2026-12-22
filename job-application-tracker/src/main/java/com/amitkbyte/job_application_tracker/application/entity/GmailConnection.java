package com.amitkbyte.job_application_tracker.application.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "gmail_connections")
public class GmailConnection {
    @Id
    @Column(name = "user_id")
    private Long userId;
    @Column(nullable = false, length = 4096)
    private String encryptedRefreshToken;
    @Column(nullable = false)
    private Instant connectedAt;

    protected GmailConnection() {}
    public GmailConnection(Long userId, String encryptedRefreshToken) {
        this.userId = userId;
        this.encryptedRefreshToken = encryptedRefreshToken;
        this.connectedAt = Instant.now();
    }
    public Long getUserId() { return userId; }
    public String getEncryptedRefreshToken() { return encryptedRefreshToken; }
    public Instant getConnectedAt() { return connectedAt; }
    public void updateToken(String value) { encryptedRefreshToken = value; connectedAt = Instant.now(); }
}
