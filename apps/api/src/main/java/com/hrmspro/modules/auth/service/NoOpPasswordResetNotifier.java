package com.hrmspro.modules.auth.service;

import com.hrmspro.modules.user.domain.User;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;

/**
 * Fallback notifier used when no email/SMTP delivery provider is configured.
 * Does not log raw tokens and does not claim an email was sent.
 */
@Service
@ConditionalOnMissingBean(value = PasswordResetNotifier.class, ignored = NoOpPasswordResetNotifier.class)
public class NoOpPasswordResetNotifier implements PasswordResetNotifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(NoOpPasswordResetNotifier.class);

    @Override
    public void sendPasswordReset(User user, String rawResetToken, OffsetDateTime expiresAt) {
        LOGGER.warn(
            "Password reset token created for userId={} (expiresAt={}), but no email delivery provider is configured. Configure an SMTP/email PasswordResetNotifier bean to deliver reset links.",
            user.getId(),
            expiresAt
        );
    }
}
