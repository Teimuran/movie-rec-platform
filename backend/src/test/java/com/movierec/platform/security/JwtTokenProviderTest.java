package com.movierec.platform.security;

import com.movierec.platform.user.Role;
import com.movierec.platform.user.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(
            "unit-test-only-secret-key-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8));
    private static final UUID USER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private JwtTokenProvider tokenProvider;
    private User user;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(new JwtProperties(SECRET, 900_000, 604_800_000));
        user = User.builder()
                .id(USER_ID)
                .email("jwt@example.com")
                .passwordHash("hash")
                .nickname("JWT")
                .role(Role.ROLE_ADMIN)
                .build();
    }

    @Test
    void accessTokenCarriesSubjectUserIdRoleAndType() {
        String token = tokenProvider.generateAccessToken(user);
        Claims claims = tokenProvider.parseClaims(token);

        assertThat(claims.getSubject()).isEqualTo("jwt@example.com");
        assertThat(claims.get(JwtTokenProvider.CLAIM_USER_ID, String.class)).isEqualTo(USER_ID.toString());
        assertThat(claims.get(JwtTokenProvider.CLAIM_ROLE, String.class)).isEqualTo("ROLE_ADMIN");
        assertThat(tokenProvider.isAccessToken(claims)).isTrue();
        assertThat(tokenProvider.isRefreshToken(claims)).isFalse();
        assertThat(tokenProvider.roleOf(claims)).isEqualTo(Role.ROLE_ADMIN);
        assertThat(claims.getExpiration()).isNotNull();
    }

    @Test
    void refreshTokenIsNotAcceptedAsAccessToken() {
        String refreshToken = tokenProvider.generateRefreshToken(user);

        Claims claims = tokenProvider.parseClaims(refreshToken);
        assertThat(tokenProvider.isRefreshToken(claims)).isTrue();
        assertThat(tokenProvider.parseAccessToken(refreshToken)).isEmpty();
    }

    @Test
    void accessTokenIsAcceptedByAccessParser() {
        String accessToken = tokenProvider.generateAccessToken(user);

        Optional<Claims> parsed = tokenProvider.parseAccessToken(accessToken);
        assertThat(parsed).isPresent();
        assertThat(parsed.orElseThrow().getSubject()).isEqualTo("jwt@example.com");
    }

    @Test
    void malformedOrTamperedTokenIsRejected() {
        assertThat(tokenProvider.parseAccessToken("not-a-token")).isEmpty();
        assertThat(tokenProvider.parseAccessToken(tokenProvider.generateAccessToken(user) + "tampered")).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        JwtTokenProvider expiredProvider =
                new JwtTokenProvider(new JwtProperties(SECRET, -1_000, -1_000));

        String expired = expiredProvider.generateAccessToken(user);

        assertThat(expiredProvider.parseAccessToken(expired)).isEmpty();
    }

    @Test
    void shortSecretIsRejectedAtStartup() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new JwtTokenProvider(new JwtProperties(shortSecret, 1_000, 2_000)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }
}
