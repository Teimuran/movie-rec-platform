package com.movierec.platform.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.util.List;

/**
 * Subset of TMDB v3 JSON payloads used by the platform. Unknown fields are
 * ignored so the client keeps working when TMDB adds new properties.
 */
public final class TmdbDtos {

    private TmdbDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Genre(Long id, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CollectionRef(Long id, String name, String posterPath, String backdropPath) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CastMember(
            Long id,
            String name,
            String character,
            String profilePath,
            Integer order
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CrewMember(
            Long id,
            String name,
            String job,
            String department,
            String profilePath
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Credits(List<CastMember> cast, List<CrewMember> crew) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Image(
            String filePath,
            Integer width,
            Integer height,
            Double aspectRatio,
            @com.fasterxml.jackson.annotation.JsonProperty("iso_639_1") String language
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Images(List<Image> backdrops, List<Image> posters) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Video(
            String key,
            String site,
            String type,
            Boolean official,
            @com.fasterxml.jackson.annotation.JsonProperty("iso_639_1") String language
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Videos(List<Video> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReleaseDate(String certification, Integer type) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CountryReleaseDates(
            @com.fasterxml.jackson.annotation.JsonProperty("iso_3166_1") String countryCode,
            List<ReleaseDate> releaseDates
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReleaseDates(List<CountryReleaseDates> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Movie(
            Long id,
            String title,
            String originalTitle,
            String overview,
            String releaseDate,
            BigDecimal voteAverage,
            String posterPath,
            String backdropPath,
            List<Genre> genres,
            CollectionRef belongsToCollection,
            Credits credits,
            Images images,
            Videos videos,
            ReleaseDates releaseDates
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SearchResponse(
            List<Movie> results,
            Integer page,
            Integer totalPages,
            Integer totalResults
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CollectionResponse(
            Long id,
            String name,
            List<Movie> parts
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CombinedCast(
            Long id,
            String title,
            String originalTitle,
            String releaseDate,
            BigDecimal voteAverage,
            String posterPath,
            String character
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CombinedCrew(
            Long id,
            String title,
            String originalTitle,
            String releaseDate,
            BigDecimal voteAverage,
            String posterPath,
            String job,
            String department
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CombinedCredits(List<CombinedCast> cast, List<CombinedCrew> crew) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Person(
            Long id,
            String name,
            String biography,
            String birthday,
            String profilePath,
            String knownForDepartment,
            CombinedCredits combinedCredits
    ) {
    }
}
