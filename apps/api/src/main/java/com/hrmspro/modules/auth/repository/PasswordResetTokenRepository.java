package com.hrmspro.modules.auth.repository;

import com.hrmspro.modules.auth.domain.PasswordResetToken;
import com.hrmspro.modules.user.domain.User;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
        UPDATE PasswordResetToken prt
        SET prt.usedAt = :usedAt
        WHERE prt.tokenHash = :tokenHash
          AND prt.usedAt IS NULL
          AND prt.expiresAt > :usedAt
        """)
    int markUsedIfUsable(@Param("tokenHash") String tokenHash, @Param("usedAt") OffsetDateTime usedAt);

    void deleteByExpiresAtBefore(OffsetDateTime timestamp);

    void deleteByUser(User user);
}
