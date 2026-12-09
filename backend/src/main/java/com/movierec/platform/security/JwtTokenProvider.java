package com.movierec.platform.security;

import com.movierec.platform.user.Role;
import com.movierec.platform.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Issues and parses stateless HMAC-SHA256 JWTs. Access and refresh tokens are
 * distinguishable via the {@code typ} claim; only access tokens authenticate API
 * requests.
 */
@Component
public class JwtTokenProvider {

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_TOKEN_TYPE = "typ";
    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(properties.secret());
        } catch (RuntimeException ex) {
            throw new IllegalStateException("app.jwt.secret must be a valid Base64 value", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret must decode to at least 256 bits (32 bytes); generate one with: openssl rand -base64 48");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(User user) {
        return generateToken(user, properties.accessExpirationMs(), TOKEN_TYPE_ACCESS);
    }

    public String generateRefreshToken(User user) {
        return generateToken(user, properties.refreshExpirationMs(), TOKEN_TYPE_REFRESH);
    }

    public long accessExpirationMs() {
        return properties.accessExpirationMs();
    }

    public long refreshExpirationMs() {
        return properties.refreshExpirationMs();
    }

    /**
     * Parses and verifies the signature/expiration of a token.
     *
     * @throws JwtException if the token is malformed, tampered with or expired
     */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(Claims claims) {
        return TOKEN_TYPE_ACCESS.equals(claims.get(CLAIM_TOKEN_TYPE, String.class));
    }

    public boolean isRefreshToken(Claims claims) {
        return TOKEN_TYPE_REFRESH.equals(claims.get(CLAIM_TOKEN_TYPE, String.class));
    }

    /**
     * Attempts to parse a token as an access token. Returns empty for malformed,
     * expired, tampered or refresh tokens instead of leaking parser details.
     */
    public Optional<Claims> parseAccessToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return isAccessToken(claims) ? Optional.of(claims) : Optional.empty();
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public Role roleOf(Claims claims) {
        return Role.valueOf(claims.get(CLAIM_ROLE, String.class));
    }

    private String generateToken(User user, long expirationMs, String tokenType) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim(CLAIM_USER_ID, user.getId().toString())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_TOKEN_TYPE, tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }
}
