package com.movierec.platform.catalog.service;

/**
 * Service payload plus degradation metadata. Controllers translate this into
 * {@code X-Degraded-Mode} / {@code X-Degraded-Message} response headers.
 */
public record ServiceResult<T>(
        T data,
        boolean degraded,
        String message
) {

    public static final String LOCAL_FALLBACK_MESSAGE =
            "Внешний API недоступен. Показаны данные из локального каталога.";

    public static <T> ServiceResult<T> ok(T data) {
        return new ServiceResult<>(data, false, null);
    }

    public static <T> ServiceResult<T> degraded(T data) {
        return new ServiceResult<>(data, true, LOCAL_FALLBACK_MESSAGE);
    }
}
