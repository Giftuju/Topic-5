package com.campus.courseqa.security;

import com.campus.courseqa.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and verifies JSON Web Tokens (JWT — a signed, compact token that proves
 * who the caller is without the server storing a session).
 *
 * <p>The token payload contains: subject = user id, username, role, issued-at and expiry.
 * It is signed with HMAC-SHA256 using a secret key; any tampering invalidates the signature.</p>
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationSeconds;

    public JwtService(AppProperties properties) {
        String secret = properties.getSecurity().getJwt().getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.security.jwt.secret must be at least 32 bytes long");
        }
        long minutes = properties.getSecurity().getJwt().getExpirationMinutes();
        if (minutes <= 0) {
            throw new IllegalStateException("app.security.jwt.expiration-minutes must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = minutes * 60;
    }

    /** Builds a signed token for a freshly authenticated user. */
    public String generateToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expirationSeconds);
        return Jwts.builder()
                .subject(String.valueOf(principal.getId()))
                .claim("username", principal.getUsername())
                .claim("role", principal.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifies the signature and expiry, returning the user id stored in the subject.
     *
     * @throws JwtException if the token is malformed, tampered with or expired
     */
    public Long extractUserId(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        try {
            return Long.valueOf(claims.getSubject());
        } catch (NumberFormatException ex) {
            throw new JwtException("Token subject is not a valid user id");
        }
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
