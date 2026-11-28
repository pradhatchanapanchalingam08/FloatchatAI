package com.floatchat.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** Issues and validates HS256 JWT access tokens. Refuses to start in prod with a weak/default secret. */
@Service
public class JwtService {

    private static final String DEV_MARKER = "dev-only";

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    private final Environment environment;
    private SecretKey key;

    public JwtService(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    void init() {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes.");
        }
        if (environment.acceptsProfiles(Profiles.of("prod")) && secret.contains(DEV_MARKER)) {
            throw new IllegalStateException("Refusing to start with the development JWT secret in the 'prod' profile. Set JWT_SECRET.");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(UserDetails user, Map<String, Object> extraClaims) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(extraClaims)
                .subject(user.getUsername())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(key)
                .compact();
    }

    /** Returns the subject if the token is well-formed, signed by us and not expired; otherwise empty. */
    public Optional<String> validateAndGetSubject(String token) {
        try {
            return Optional.ofNullable(extractClaim(token, Claims::getSubject));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return resolver.apply(claims);
    }
}
