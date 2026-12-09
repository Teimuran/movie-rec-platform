package com.movierec.platform.common.media;

import com.movierec.platform.integration.tmdb.TmdbProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Builds direct TMDB CDN URLs. The backend never proxies or stores media bytes.
 */
@Component
public class TmdbMediaUrlBuilder {

    public static final String POSTER_SIZE = "w500";
    public static final String PROFILE_SIZE = "w300";
    public static final String BACKDROP_PREVIEW_SIZE = "w780";
    public static final String BACKDROP_FULL_SIZE = "original";

    private final String imageBaseUrl;

    @Autowired
    public TmdbMediaUrlBuilder(TmdbProperties properties) {
        this(properties.imageBaseUrl());
    }

    public TmdbMediaUrlBuilder(String imageBaseUrl) {
        String base = imageBaseUrl == null || imageBaseUrl.isBlank()
                ? "https://image.tmdb.org/t/p/"
                : imageBaseUrl;
        this.imageBaseUrl = base.endsWith("/") ? base : base + "/";
    }

    public String poster(String filePath) {
        return url(POSTER_SIZE, filePath);
    }

    public String profile(String filePath) {
        return url(PROFILE_SIZE, filePath);
    }

    public String backdropPreview(String filePath) {
        return url(BACKDROP_PREVIEW_SIZE, filePath);
    }

    public String backdropFull(String filePath) {
        return url(BACKDROP_FULL_SIZE, filePath);
    }

    public String youtubeEmbedUrl(String youtubeId) {
        return youtubeId == null || youtubeId.isBlank()
                ? null
                : "https://www.youtube.com/embed/" + youtubeId;
    }

    private String url(String size, String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return null;
        }
        if (filePath.startsWith("http://") || filePath.startsWith("https://")) {
            return filePath;
        }
        String normalized = filePath.startsWith("/") ? filePath : "/" + filePath;
        return imageBaseUrl + size + normalized;
    }
}
