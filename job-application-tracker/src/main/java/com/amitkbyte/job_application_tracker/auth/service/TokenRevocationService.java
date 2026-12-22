package com.amitkbyte.job_application_tracker.auth.service;

import com.amitkbyte.job_application_tracker.auth.entity.RevokedAccessToken;
import com.amitkbyte.job_application_tracker.auth.repository.RevokedAccessTokenRepository;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenRevocationService {
    private final RevokedAccessTokenRepository tokens;

    public TokenRevocationService(RevokedAccessTokenRepository tokens) { this.tokens = tokens; }

    public boolean isRevoked(String tokenId) { return tokens.existsById(tokenId); }

    @Transactional
    public void revoke(JwtService.TokenClaims claims) {
        tokens.deleteByExpiresAtBefore(Instant.now());
        tokens.save(new RevokedAccessToken(claims.id(), claims.expiresAt()));
    }
}
