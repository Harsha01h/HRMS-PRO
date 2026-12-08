package com.hrmspro.modules.auth.service;

import com.hrmspro.modules.user.domain.User;
import java.time.OffsetDateTime;

/**
 * Abstraction for delivering password reset instructions to a user.
 */
public interface PasswordResetNotifier {

    void sendPasswordReset(User user, String rawResetToken, OffsetDateTime expiresAt);
}
