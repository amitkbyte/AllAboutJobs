package com.amitkbyte.job_application_tracker.application.entity;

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
@Table(name = "gmail_job_leads", indexes = @Index(name = "idx_gmail_job_leads_user_received", columnList = "user_id, received_at"),
    uniqueConstraints = @UniqueConstraint(name = "uk_gmail_job_lead_message", columnNames = {"user_id", "gmail_message_id"}))
public class GmailJobLead {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "gmail_message_id", nullable = false, length = 180)
    private String gmailMessageId;
    @Column(nullable = false, length = 160)
    private String company;
    @Column(nullable = false, length = 180)
    private String role;
    @Column(length = 180)
    private String senderName;
    @Column(nullable = false, length = 500)
    private String subject;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected GmailJobLead() {}
    public GmailJobLead(Long userId, String gmailMessageId, String company, String role,
            String senderName, String subject, Instant receivedAt) {
        this.userId = userId;
        this.gmailMessageId = gmailMessageId;
        this.company = company;
        this.role = role;
        this.senderName = senderName;
        this.subject = subject;
        this.receivedAt = receivedAt;
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getGmailMessageId() { return gmailMessageId; }
    public String getCompany() { return company; }
    public String getRole() { return role; }
    public String getSenderName() { return senderName; }
    public String getSubject() { return subject; }
    public Instant getReceivedAt() { return receivedAt; }
}
