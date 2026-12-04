package com.tarakki.member.serviceImpl;

import com.tarakki.member.entity.Member;
import com.tarakki.member.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtServiceImpl implements JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String generateToken(Member member) {
        return buildToken(member, null);
    }

    @Override
    public String generateToken(Member member, String role) {
        return buildToken(member, role);
    }

    private String buildToken(Member member, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        JwtBuilder builder = Jwts.builder()
                .subject(member.getMemberId().toString())
                .claim("firstName", member.getFirstName())
                .claim("lastName", member.getLastName())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey, Jwts.SIG.HS256);

        if (role != null && !role.isBlank()) {
            builder.claim("role", role);
        }

        return builder.compact();
    }

    @Override
    public long getExpiresInSeconds() {
        return expirationMs / 1000;
    }

    @Override
    public UUID extractMemberId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    @Override
    public boolean isTokenValid(String token) {
        try {
            String subject = parseClaims(token).getSubject();
            if (subject == null) {
                return false;
            }
            UUID.fromString(subject);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
