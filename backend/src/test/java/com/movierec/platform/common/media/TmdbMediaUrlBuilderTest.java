package com.movierec.platform.common.media;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TmdbMediaUrlBuilderTest {

    private final TmdbMediaUrlBuilder builder =
            new TmdbMediaUrlBuilder("https://image.tmdb.org/t/p/");

    @Test
    void buildsZeroProxyCdnUrls() {
        assertThat(builder.poster("/poster.jpg"))
                .isEqualTo("https://image.tmdb.org/t/p/w500/poster.jpg");
        assertThat(builder.profile("/person.jpg"))
                .isEqualTo("https://image.tmdb.org/t/p/w300/person.jpg");
        assertThat(builder.backdropPreview("/backdrop.jpg"))
                .isEqualTo("https://image.tmdb.org/t/p/w780/backdrop.jpg");
        assertThat(builder.backdropFull("/backdrop.jpg"))
                .isEqualTo("https://image.tmdb.org/t/p/original/backdrop.jpg");
    }

    @Test
    void normalizesMissingLeadingSlashAndBaseTrailingSlash() {
        TmdbMediaUrlBuilder noSlash = new TmdbMediaUrlBuilder("https://image.tmdb.org/t/p");

        assertThat(noSlash.poster("poster.jpg"))
                .isEqualTo("https://image.tmdb.org/t/p/w500/poster.jpg");
    }

    @Test
    void returnsNullForBlankPathAndPreservesAbsoluteUrls() {
        assertThat(builder.poster(null)).isNull();
        assertThat(builder.poster("  ")).isNull();
        assertThat(builder.poster("https://cdn.example.com/poster.jpg"))
                .isEqualTo("https://cdn.example.com/poster.jpg");
    }

    @Test
    void buildsYouTubeEmbedUrl() {
        assertThat(builder.youtubeEmbedUrl("zSWdZVtXT7E"))
                .isEqualTo("https://www.youtube.com/embed/zSWdZVtXT7E");
        assertThat(builder.youtubeEmbedUrl("")).isNull();
    }
}
