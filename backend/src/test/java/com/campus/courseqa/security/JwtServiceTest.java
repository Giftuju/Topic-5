package com.campus.courseqa.security;

import com.campus.courseqa.config.AppProperties;
import com.campus.courseqa.user.Role;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-0123456789-0123456789-abcdef";

    private static AppProperties properties(String secret, long minutes) {
        AppProperties properties = new AppProperties();
        properties.getSecurity().getJwt().setSecret(secret);
        properties.getSecurity().getJwt().setExpirationMinutes(minutes);
        return properties;
    }

    private static UserPrincipal principal() {
        return new UserPrincipal(42L, "student1", "hash", "Student One", Role.STUDENT, true);
    }

    @Test
    void generatesASignedTokenThatRoundTripsTheUserId() {
        JwtService service = new JwtService(properties(SECRET, 30));

        String token = service.generateToken(principal());

        assertEquals(3, token.split("\\.").length, "JWT must have header.payload.signature");
        assertEquals(42L, service.extractUserId(token));
        assertEquals(1800L, service.getExpirationSeconds());
    }

    @Test
    void rejectsATamperedToken() {
        JwtService service = new JwtService(properties(SECRET, 30));
        String token = service.generateToken(principal());
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "AAAA" + token.substring(token.length() - 4);

        assertThrows(JwtException.class, () -> service.extractUserId(tampered));
    }

    @Test
    void rejectsATokenSignedWithAnotherSecret() {
        JwtService service = new JwtService(properties(SECRET, 30));
        JwtService other = new JwtService(properties(SECRET.replace("unit-test", "other-key"), 30));

        String foreignToken = other.generateToken(principal());

        assertThrows(JwtException.class, () -> service.extractUserId(foreignToken));
    }

    @Test
    void rejectsAnExpiredToken() {
        JwtService service = new JwtService(properties(SECRET, 30));
        String expired = Jwts.builder()
                .subject("42")
                .issuedAt(Date.from(Instant.now().minusSeconds(7200)))
                .expiration(Date.from(Instant.now().minusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        assertThrows(JwtException.class, () -> service.extractUserId(expired));
    }

    @Test
    void refusesToStartWithASecretShorterThan256Bits() {
        assertThrows(IllegalStateException.class, () -> new JwtService(properties("too-short", 30)));
    }

    @Test
    void refusesNonPositiveExpiration() {
        assertThrows(IllegalStateException.class, () -> new JwtService(properties(SECRET, 0)));
    }
}
