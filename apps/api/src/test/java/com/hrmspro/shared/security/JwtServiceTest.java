package com.hrmspro.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class JwtServiceTest {

    private static final String TEST_SECRET = "isolated-test-signing-key-at-least-32-bytes";

    @Test
    void rejectsWeakSecretOnStartup() {
        JwtProperties props = new JwtProperties();
        props.setSecret("too-short");
        JwtService service = new JwtService(props, new MockEnvironment());

        assertThatThrownBy(service::validateConfiguration)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("32 bytes");
    }

    @Test
    void rejectsDefaultDevSecretInProdProfile() {
        JwtProperties props = new JwtProperties();
        props.setSecret("change-me-with-a-minimum-32-character-secret");
        MockEnvironment env = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        env.setActiveProfiles("prod");
        JwtService service = new JwtService(props, env);

        assertThatThrownBy(service::validateConfiguration)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("production");
    }

    @Test
    void rejectsExpiredAndWrongIssuerTokens() {
        JwtProperties props = new JwtProperties();
        props.setIssuer("hrms-pro-api-test");
        props.setSecret(TEST_SECRET);
        props.setAccessTokenTtl(Duration.ofMinutes(15));
        JwtService service = new JwtService(props, new MockEnvironment());
        service.validateConfiguration();

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("alice@hrmspro.com");
        user.setRole(Role.EMPLOYEE);
        user.setStatus(AccountStatus.ACTIVE);

        String valid = service.generateAccessToken(user);
        assertThat(service.isValid(valid, new AuthUserPrincipal(user))).isTrue();

        String expired = Jwts.builder()
            .issuer("hrms-pro-api-test")
            .subject(user.getEmail())
            .issuedAt(Date.from(OffsetDateTime.now().minusHours(2).toInstant()))
            .expiration(Date.from(OffsetDateTime.now().minusMinutes(5).toInstant()))
            .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
            .compact();

        assertThatThrownBy(() -> service.extractUsername(expired))
            .isInstanceOf(ExpiredJwtException.class);

        String wrongIssuer = Jwts.builder()
            .issuer("other-issuer")
            .subject(user.getEmail())
            .issuedAt(Date.from(OffsetDateTime.now().toInstant()))
            .expiration(Date.from(OffsetDateTime.now().plusMinutes(10).toInstant()))
            .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
            .compact();

        assertThatThrownBy(() -> service.extractUsername(wrongIssuer))
            .isInstanceOf(io.jsonwebtoken.IncorrectClaimException.class);
    }
}
