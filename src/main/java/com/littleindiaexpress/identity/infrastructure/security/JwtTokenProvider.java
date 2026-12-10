package com.littleindiaexpress.identity.infrastructure.security;

import com.littleindiaexpress.identity.application.port.out.AccessTokenIssuer;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Component
@EnableConfigurationProperties(SecurityProperties.class)
public class JwtTokenProvider implements AccessTokenIssuer {

    private final SecurityProperties properties;
    private final SecretKey key;

    public JwtTokenProvider(SecurityProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.jwtSecret().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String createAccessToken(UUID userId, List<String> roles, List<String> permissions, Instant issuedAt) {
        Instant expiresAt = issuedAt.plusSeconds(accessTokenSeconds());
        return Jwts.builder()
                .subject(userId.toString())
                .claim("roles", roles == null ? List.of() : roles)
                .claim("permissions", permissions == null ? List.of() : permissions)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    public AccessToken parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        @SuppressWarnings("unchecked")
        List<String> permissions = claims.get("permissions", List.class);
        return new AccessToken(
                UUID.fromString(claims.getSubject()),
                roles == null ? List.of() : roles,
                permissions == null ? List.of() : permissions
        );
    }

    @Override
    public long accessTokenSeconds() {
        return properties.accessTokenMinutes() * 60L;
    }

    @Override
    public int refreshTokenDays() {
        return properties.refreshTokenDays();
    }

    public record AccessToken(UUID userId, List<String> roles, List<String> permissions) {
    }
}
