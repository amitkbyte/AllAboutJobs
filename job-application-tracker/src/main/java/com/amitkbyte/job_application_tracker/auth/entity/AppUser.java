package com.amitkbyte.job_application_tracker.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "app_users", uniqueConstraints = @UniqueConstraint(name = "uk_app_users_email", columnNames = "email"))
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(length = 180)
    private String location;

    @Column(length = 500)
    private String preferredRoles;

    @Column(length = 1200)
    private String preferredCompanies;

    @Column(length = 80)
    private String workPreference;

    @Column(length = 80)
    private String experienceLevel;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected AppUser() {}

    public AppUser(String fullName, String email, String passwordHash) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public String getLocation() { return location; }
    public String getPreferredRoles() { return preferredRoles; }
    public String getPreferredCompanies() { return preferredCompanies; }
    public String getWorkPreference() { return workPreference; }
    public String getExperienceLevel() { return experienceLevel; }

    public void updateProfile(String fullName, String email, String location, String preferredRoles, String preferredCompanies,
                              String workPreference, String experienceLevel) {
        this.fullName = fullName;
        this.email = email;
        this.location = location;
        this.preferredRoles = preferredRoles;
        this.preferredCompanies = preferredCompanies;
        this.workPreference = workPreference;
        this.experienceLevel = experienceLevel;
    }
}
