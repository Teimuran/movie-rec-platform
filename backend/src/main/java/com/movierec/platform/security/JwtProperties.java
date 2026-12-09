package com.movierec.platform.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Externalized JWT configuration ({@code app.jwt.*}).
 *
 * @param secret             Base64-encoded HMAC secret (>= 256 bits after decoding)
 * @param accessExpirationMs access-token lifetime in milliseconds
 * @param refreshExpirationMs refresh-token lifetime in milliseconds
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank String secret,
        @Positive long accessExpirationMs,
        @Positive long refreshExpirationMs
) {
}
