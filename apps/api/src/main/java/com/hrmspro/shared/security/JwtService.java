package com.hrmspro.shared.security;

import com.hrmspro.modules.user.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String DEFAULT_DEV_SECRET = "change-me-with-a-minimum-32-character-secret";
    private static final String EXAMPLE_DEV_SECRET = "replace-with-a-long-random-secret-at-least-32-characters";

    private final JwtProperties jwtProperties;
    private final Environment environment;

    public JwtService(JwtProperties jwtProperties, Environment environment) {
        this.jwtProperties = jwtProperties;
        this.environment = environment;
    }

    @PostConstruct
    void validateConfiguration() {
        String secret = jwtProperties.getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("APP_SECURITY_JWT_SECRET must be at least 32 bytes.");
        }

        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (isProd && (DEFAULT_DEV_SECRET.equals(secret) || EXAMPLE_DEV_SECRET.equals(secret))) {
            throw new IllegalStateException("Default development JWT secret cannot be used in production.");
        }
    }

    public String generateAccessToken(User user) {
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime expiresAt = now.plus(jwtProperties.getAccessTokenTtl());

        return Jwts.builder()
            .issuer(jwtProperties.getIssuer())
            .subject(user.getEmail())
            .issuedAt(Date.from(now.toInstant()))
            .expiration(Date.from(expiresAt.toInstant()))
            .claims(Map.of(
                "role", user.getRole().name(),
                "userId", user.getId().toString(),
                "tv", user.getTokenVersion()
            ))
            .signWith(signingKey())
            .compact();
    }

    public OffsetDateTime extractExpiration(String token) {
        return parseClaims(token).getExpiration().toInstant().atOffset(ZoneOffset.UTC);
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isValid(String token, AuthUserPrincipal principal) {
        Claims claims = parseClaims(token);
        String username = claims.getSubject();
        Integer tokenVersionClaim = claims.get("tv", Integer.class);
        int tokenTv = tokenVersionClaim != null ? tokenVersionClaim : 0;
        int currentTv = principal.getUser().getTokenVersion();
        return principal.isEnabled()
            && username != null
            && username.equalsIgnoreCase(principal.getUsername())
            && tokenTv == currentTv
            && claims.getExpiration().toInstant().atOffset(ZoneOffset.UTC).isAfter(OffsetDateTime.now());
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .requireIssuer(jwtProperties.getIssuer())
            .verifyWith(signingKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
