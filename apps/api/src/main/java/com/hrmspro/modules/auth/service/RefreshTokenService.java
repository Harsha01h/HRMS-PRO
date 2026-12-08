package com.hrmspro.modules.auth.service;

import com.hrmspro.modules.auth.domain.RefreshToken;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.JwtProperties;
import java.time.OffsetDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;
    private final TokenHashService tokenHashService;

    public RefreshTokenService(
        RefreshTokenRepository refreshTokenRepository,
        JwtProperties jwtProperties,
        TokenHashService tokenHashService
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtProperties = jwtProperties;
        this.tokenHashService = tokenHashService;
    }

    @Transactional
    public TokenValue create(User user) {
        String rawToken = tokenHashService.generateToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(tokenHashService.hash(rawToken));
        refreshToken.setExpiresAt(OffsetDateTime.now().plus(jwtProperties.getRefreshTokenTtl()));

        refreshTokenRepository.save(refreshToken);
        return new TokenValue(rawToken, refreshToken.getExpiresAt());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public User consumeForRefresh(String rawToken) {
        String tokenHash = tokenHashService.hash(rawToken);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid."));

        if (refreshToken.getRevokedAt() != null) {
            revokeAll(refreshToken.getUser());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has been revoked.");
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (!refreshToken.getExpiresAt().isAfter(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has expired.");
        }

        User user = refreshToken.getUser();
        if (user.getStatus() != AccountStatus.ACTIVE) {
            revokeAll(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "User account is not active.");
        }

        int updated = refreshTokenRepository.revokeIfActive(tokenHash, now);
        if (updated != 1) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has already been used or revoked.");
        }

        return user;
    }

    @Transactional
    public void revoke(String rawToken) {
        String tokenHash = tokenHashService.hash(rawToken);
        refreshTokenRepository.revokeIfActive(tokenHash, OffsetDateTime.now());
    }

    @Transactional
    public void revokeAll(User user) {
        refreshTokenRepository.revokeAllActiveByUser(user, OffsetDateTime.now());
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void deleteExpiredTokens() {
        refreshTokenRepository.deleteByExpiresAtBefore(OffsetDateTime.now());
    }

    public record TokenValue(String rawToken, OffsetDateTime expiresAt) {
    }
}

