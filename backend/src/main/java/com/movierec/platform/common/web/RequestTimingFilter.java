package com.movierec.platform.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Writes one structured line to STDOUT for every HTTP request, including the
 * wall-clock execution time in milliseconds.
 *
 * <p>The project must expose request execution time in the runtime log to
 * validate the non-functional latency requirements (see
 * {@code Выработка требований.md}, section 4). The filter is ordered outermost
 * so the measured duration covers the full chain: servlet container, Spring
 * Security and the MVC handler.</p>
 *
 * <p>Format (key=value, one line per request):</p>
 * <pre>http_request method=GET path=/api/v1/movies/top status=200 duration_ms=7</pre>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestTimingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestTimingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startedAt = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startedAt) / 1_000_000L;
            log.info("http_request method={} path={} status={} duration_ms={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus(),
                    durationMs);
        }
    }
}
