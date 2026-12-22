package com.amitkbyte.job_application_tracker.auth.repository;

import com.amitkbyte.job_application_tracker.auth.entity.RevokedAccessToken;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedAccessTokenRepository extends JpaRepository<RevokedAccessToken, String> {
    void deleteByExpiresAtBefore(Instant instant);
}
