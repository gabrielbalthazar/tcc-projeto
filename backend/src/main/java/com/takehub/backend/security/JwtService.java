package com.takehub.backend.security;

import com.takehub.backend.auth.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMinutes;
    private final long rememberMeDays;

    public JwtService(
            @Value("${takehub.jwt.secret}") String secret,
            @Value("${takehub.jwt.expiration-minutes}") long expirationMinutes,
            @Value("${takehub.jwt.remember-me-days}") long rememberMeDays
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes());
        this.expirationMinutes = expirationMinutes;
        this.rememberMeDays = rememberMeDays;
    }

    public String generateToken(User user) {
        return generateToken(user, false);
    }

    public String generateToken(User user, boolean lembrarMe) {
        Instant now = Instant.now();
        Instant expiration = lembrarMe
                ? now.plus(rememberMeDays, ChronoUnit.DAYS)
                : now.plus(expirationMinutes, ChronoUnit.MINUTES);
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("tipo", user.getTipo().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
