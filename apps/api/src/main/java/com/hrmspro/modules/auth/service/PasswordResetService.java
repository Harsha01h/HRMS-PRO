package com.hrmspro.modules.auth.service;

import com.hrmspro.modules.auth.domain.PasswordResetToken;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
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
public class PasswordResetService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtProperties jwtProperties;
    private final TokenHashService tokenHashService;

    public PasswordResetService(
        PasswordResetTokenRepository passwordResetTokenRepository,
        JwtProperties jwtProperties,
        TokenHashService tokenHashService
    ) {
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.jwtProperties = jwtProperties;
        this.tokenHashService = tokenHashService;
    }

    @Transactional
    public IssuedResetToken issueToken(User user) {
        passwordResetTokenRepository.deleteByUser(user);
        String rawToken = tokenHashService.generateToken();
        OffsetDateTime expiresAt = OffsetDateTime.now().plus(jwtProperties.getResetTokenTtl());

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(tokenHashService.hash(rawToken));
        token.setExpiresAt(expiresAt);
        passwordResetTokenRepository.save(token);

        return new IssuedResetToken(rawToken, expiresAt);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public User consume(String rawToken) {
        String tokenHash = tokenHashService.hash(rawToken);
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Reset token is invalid."));

        if (!token.isUsable()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reset token has expired or was already used.");
        }

        User user = token.getUser();
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Suspended accounts cannot reset passwords.");
        }

        int updated = passwordResetTokenRepository.markUsedIfUsable(tokenHash, OffsetDateTime.now());
        if (updated != 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reset token has expired or was already used.");
        }

        return user;
    }

    @Scheduled(cron = "0 30 * * * *")
    @Transactional
    public void deleteExpiredTokens() {
        passwordResetTokenRepository.deleteByExpiresAtBefore(OffsetDateTime.now());
    }

    public record IssuedResetToken(String rawToken, OffsetDateTime expiresAt) {
    }
}

