package com.hrmspro.modules.auth.dto;

import com.hrmspro.modules.user.dto.UserResponse;
import java.time.OffsetDateTime;

public record AuthSessionResponse(
    String accessToken,
    String refreshToken,
    OffsetDateTime expiresAt,
    UserResponse user
) {
}

