package com.movierec.platform.catalog.web;

import com.movierec.platform.catalog.service.ServiceResult;
import org.springframework.http.ResponseEntity;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Translates degradation metadata into response headers. The Russian message is
 * URL-encoded because HTTP header values are not UTF-8 safe.
 */
public final class DegradedModeHeaders {

    public static final String DEGRADED_MODE = "X-Degraded-Mode";
    public static final String DEGRADED_MESSAGE = "X-Degraded-Message";

    private DegradedModeHeaders() {
    }

    public static <T> ResponseEntity<T> ok(ServiceResult<T> result) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.degraded()) {
            builder.header(DEGRADED_MODE, "true");
            if (result.message() != null && !result.message().isBlank()) {
                builder.header(DEGRADED_MESSAGE,
                        URLEncoder.encode(result.message(), StandardCharsets.UTF_8));
            }
        }
        return builder.body(result.data());
    }
}
