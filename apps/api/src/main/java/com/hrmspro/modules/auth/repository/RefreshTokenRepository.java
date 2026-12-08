package com.hrmspro.modules.auth.repository;

import com.hrmspro.modules.auth.domain.RefreshToken;
import com.hrmspro.modules.user.domain.User;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
        UPDATE RefreshToken rt
        SET rt.revokedAt = :revokedAt
        WHERE rt.tokenHash = :tokenHash
          AND rt.revokedAt IS NULL
          AND rt.expiresAt > :revokedAt
        """)
    int revokeIfActive(@Param("tokenHash") String tokenHash, @Param("revokedAt") OffsetDateTime revokedAt);

    @Modifying
    @Query("""
        UPDATE RefreshToken rt
        SET rt.revokedAt = :revokedAt
        WHERE rt.user = :user
          AND rt.revokedAt IS NULL
        """)
    int revokeAllActiveByUser(@Param("user") User user, @Param("revokedAt") OffsetDateTime revokedAt);

    void deleteByExpiresAtBefore(OffsetDateTime timestamp);

    void deleteByUser(User user);
}

