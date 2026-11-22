package com.foundercrm.security;

import com.foundercrm.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration sessionTtl;

    public JwtService(AppProperties properties) {
        byte[] secret = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters.");
        }
        this.key = Keys.hmacShaKeyFor(secret);
        this.sessionTtl = Duration.ofHours(properties.getJwt().getExpirationHours());
    }

    public Duration sessionTtl() {
        return sessionTtl;
    }

    public String issueSession(UUID userId, String email) {
        return issue(Map.of("email", email, "kind", "session"), userId.toString(), sessionTtl);
    }

    public String issueState(UUID userId, UUID workspaceId, String provider) {
        return issue(Map.of(
                "kind", "oauth-state",
                "workspaceId", workspaceId.toString(),
                "provider", provider
        ), userId.toString(), Duration.ofMinutes(15));
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    private String issue(Map<String, Object> claims, String subject, Duration ttl) {
        Instant now = Instant.now();
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }
}
