package com.movierec.platform.catalog.mapper;

import com.movierec.platform.catalog.dto.BackdropImageDto;
import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.dto.CollectionDto;
import com.movierec.platform.catalog.dto.MovieCreditsDto;
import com.movierec.platform.catalog.dto.MovieDetailsDto;
import com.movierec.platform.catalog.dto.MovieImagesDto;
import com.movierec.platform.catalog.dto.MovieSummaryDto;
import com.movierec.platform.catalog.dto.PersonMovieDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;
import com.movierec.platform.catalog.repository.PersonFilmographyProjection;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CatalogMapper {

    private final TmdbMediaUrlBuilder mediaUrlBuilder;

    public MovieSummaryDto toSummary(CachedMovie movie) {
        return new MovieSummaryDto(
                movie.getId(),
                movie.getTitle(),
                movie.getOriginalTitle(),
                movie.getReleaseYear(),
                movie.getRating(),
                mediaUrlBuilder.poster(movie.getPosterPath()),
                movie.getDirector());
    }

    public MovieDetailsDto toDetails(CachedMovie movie) {
        List<CastMemberPreviewDto> topCast = movie.getTopCast() == null ? List.of() : movie.getTopCast();
        return new MovieDetailsDto(
                movie.getId(),
                movie.getTitle(),
                movie.getOriginalTitle(),
                movie.getReleaseYear(),
                mediaUrlBuilder.poster(movie.getPosterPath()),
                movie.getTrailerYoutubeId(),
                movie.getRating(),
                movie.getAgeRating(),
                movie.getDirector(),
                movie.getCollectionId(),
                movie.getCollectionName(),
                movie.getGenres(),
                movie.getOverview(),
                topCast);
    }

    public MovieCreditsDto toCredits(MovieCredit credit) {
        return new MovieCreditsDto(
                credit.getMovieId(),
                credit.getCastData(),
                credit.getCrewData());
    }

    public MovieImagesDto toImages(CachedMovie movie) {
        List<String> paths = movie.getBackdrops() == null ? List.of() : movie.getBackdrops();
        List<BackdropImageDto> backdrops = paths.stream()
                .map(path -> new BackdropImageDto(
                        path,
                        mediaUrlBuilder.backdropPreview(path),
                        mediaUrlBuilder.backdropFull(path)))
                .toList();
        return new MovieImagesDto(movie.getId(), backdrops);
    }

    public CollectionDto toCollection(Long id, String name, List<CachedMovie> movies) {
        List<MovieSummaryDto> summaries = movies.stream()
                .sorted(Comparator
                        .comparing(CachedMovie::getReleaseYear, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(CachedMovie::getTitle, Comparator.nullsLast(String::compareTo)))
                .map(this::toSummary)
                .toList();
        return new CollectionDto(id, name, summaries);
    }

    public PersonMovieDto toPersonMovie(PersonFilmographyProjection movie, String userStatus, Short userRating) {
        return new PersonMovieDto(
                movie.getMovieId(),
                movie.getTitle(),
                movie.getOriginalTitle(),
                movie.getReleaseYear(),
                movie.getRating(),
                mediaUrlBuilder.poster(movie.getPosterPath()),
                movie.getRole(),
                userStatus,
                userRating);
    }
}
