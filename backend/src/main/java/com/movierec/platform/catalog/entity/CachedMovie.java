package com.movierec.platform.catalog.entity;

import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Compact L2 catalog row. Heavy cast/crew payloads are stored separately in
 * {@link MovieCredit} to keep catalog scans efficient.
 */
@Entity
@Table(name = "cached_movies")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedMovie {

    /** TMDB movie id; never auto-generated. */
    @Id
    private Long id;

    @Column(name = "title", nullable = false, length = 500)
    private String title;

    @Column(name = "original_title", length = 500)
    private String originalTitle;

    @Column(name = "overview", columnDefinition = "text")
    private String overview;

    @Column(name = "release_year")
    private Short releaseYear;

    @Column(name = "rating", precision = 3, scale = 1)
    private BigDecimal rating;

    @Column(name = "age_rating", length = 10)
    private String ageRating;

    @Column(name = "poster_path", length = 500)
    private String posterPath;

    @Column(name = "director", length = 255)
    private String director;

    @Column(name = "collection_id")
    private Long collectionId;

    @Column(name = "collection_name", length = 255)
    private String collectionName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_cast", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<CastMemberPreviewDto> topCast = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "backdrops", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> backdrops = new ArrayList<>();

    @Column(name = "trailer_youtube_id", length = 20)
    private String trailerYoutubeId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "genres", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> genres = new ArrayList<>();

    @Column(name = "cached_at", nullable = false)
    @Builder.Default
    private Instant cachedAt = Instant.now();
}
