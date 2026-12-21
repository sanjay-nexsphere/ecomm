package com.smashpoint.config;

import com.smashpoint.auth.entities.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey key;
    private final long userExpiryMillis;
    private final long guestExpiryMillis = 45 * 60 * 1000L;

    public JwtService(AppProperties properties) {
        this.key = Keys.hmacShaKeyFor(properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
        this.userExpiryMillis = properties.getJwt().getExpiryHours() * 60 * 60 * 1000L;
    }

    public String issueUserToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("type", "USER")
                .claim("name", user.getName())
                .claim("email", user.getEmail())
                .claim("phone", user.getPhone())
                .claim("roles", user.getRoles().stream().map(Enum::name).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(userExpiryMillis)))
                .signWith(key)
                .compact();
    }

    public String issueGuestToken(String contact, String name) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject("guest")
                .claim("type", "GUEST")
                .claim("name", name == null ? "Guest" : name)
                .claim("contact", contact)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(guestExpiryMillis)))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @SuppressWarnings("unchecked")
    public List<String> roles(Claims claims) {
        Object roles = claims.get("roles");
        if (roles instanceof List<?> list) {
            return (List<String>) list;
        }
        return List.of();
    }

    public long getUserExpirySeconds() {
        return userExpiryMillis / 1000;
    }
}
