package com.taller.security.security;

import com.taller.security.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    public static final String SESSION_COOKIE_NAME = "TALLER_SESSION";
    private final SecretKey encryptionKey;
    private final long expirationMinutes;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-minutes}") long expirationMinutes
    ) {
        if (secret == null || secret.length() < 32 || secret.toLowerCase().contains("replace-with")) {
            throw new IllegalStateException("JWT_SECRET debe contener un secreto real de al menos 32 caracteres");
        }
        this.encryptionKey = new SecretKeySpec(sha256(secret), "AES");
        this.expirationMinutes = expirationMinutes;
    }

    public String generate(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("sv", user.getSessionVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationMinutes * 60)))
                .encryptWith(encryptionKey, Jwts.ENC.A256GCM)
                .compact();
    }

    public String subject(String token) {
        return claims(token).getSubject();
    }

    public Claims claims(String token) {
        return Jwts.parser()
                .decryptWith(encryptionKey)
                .build()
                .parseEncryptedClaims(token)
                .getPayload();
    }

    public long sessionVersion(String token) {
        Number version = claims(token).get("sv", Number.class);
        return version == null ? -1L : version.longValue();
    }

    public long expirationSeconds() {
        return expirationMinutes * 60;
    }

    private byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("No se encontro SHA-256", exception);
        }
    }
}
