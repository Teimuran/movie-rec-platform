package com.movierec.platform.tracking.service;

import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.exception.MovieNotFoundException;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.service.MovieCatalogService;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import com.movierec.platform.tracking.MovieListStatus;
import com.movierec.platform.tracking.MovieReview;
import com.movierec.platform.tracking.MovieReviewRepository;
import com.movierec.platform.tracking.UserMovieInteraction;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import com.movierec.platform.tracking.dto.UserMovieListRequest;
import com.movierec.platform.tracking.dto.UserMovieListResponse;
import com.movierec.platform.tracking.exception.MovieNotInListException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Manages the three personal system lists and keeps public detailed reviews in
 * sync with short personal notes.
 */
@Service
@RequiredArgsConstructor
public class UserMovieListService {

    private final UserMovieInteractionRepository interactionRepository;
    private final MovieReviewRepository reviewRepository;
    private final CachedMovieRepository movieRepository;
    private final MovieCatalogService movieCatalogService;
    private final TmdbMediaUrlBuilder mediaUrlBuilder;

    @Transactional(readOnly = true)
    public List<UserMovieListResponse> getLists(UUID userId, MovieListStatus status) {
        List<UserMovieInteraction> interactions = status == null
                ? interactionRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                : interactionRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, status);

        List<Long> movieIds = interactions.stream().map(UserMovieInteraction::getMovieId).distinct().toList();
        Map<Long, CachedMovie> movies = movieRepository.findAllById(movieIds).stream()
                .collect(Collectors.toMap(CachedMovie::getId, Function.identity()));

        return interactions.stream()
                .filter(interaction -> movies.containsKey(interaction.getMovieId()))
                .map(interaction -> toResponse(interaction, movies.get(interaction.getMovieId())))
                .toList();
    }

    @Transactional
    public UserMovieListResponse upsert(UUID userId, UserMovieListRequest request) {
        CachedMovie movie = resolveMovie(request.movieId());
        UserMovieInteraction interaction = interactionRepository
                .findByUserIdAndMovieId(userId, request.movieId())
                .orElseGet(() -> UserMovieInteraction.builder()
                        .userId(userId)
                        .movieId(request.movieId())
                        .build());

        interaction.setStatus(request.status());
        if (request.rating() != null) {
            interaction.setRating(request.rating());
        }
        if (request.review() != null) {
            interaction.setReview(normalize(request.review()));
        }
        interaction.setUpdatedAt(Instant.now());

        UserMovieInteraction saved = interactionRepository.saveAndFlush(interaction);

        if (normalize(request.review()) != null) {
            syncDetailedReview(userId, request.movieId(), saved.getReview(), saved.getRating());
        }

        return toResponse(saved, movie);
    }

    @Transactional
    public void delete(UUID userId, Long movieId) {
        UserMovieInteraction interaction = interactionRepository
                .findByUserIdAndMovieId(userId, movieId)
                .orElseThrow(() -> new MovieNotInListException(movieId));
        interactionRepository.delete(interaction);
    }

    private void syncDetailedReview(UUID userId, Long movieId, String content, Short rating) {
        Optional<MovieReview> existing =
                reviewRepository.findFirstByUserIdAndMovieIdOrderByCreatedAtDesc(userId, movieId);
        MovieReview review = existing.orElseGet(() -> MovieReview.builder()
                .userId(userId)
                .movieId(movieId)
                .createdAt(Instant.now())
                .build());
        review.setContent(content);
        review.setRating(rating);
        reviewRepository.save(review);
    }

    private CachedMovie resolveMovie(Long movieId) {
        Optional<CachedMovie> cached = movieRepository.findById(movieId);
        if (cached.isPresent()) {
            return cached.get();
        }
        // Hydrate from TMDB when available; throws MovieNotFoundException otherwise.
        movieCatalogService.getMovie(movieId);
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));
    }

    private UserMovieListResponse toResponse(UserMovieInteraction interaction, CachedMovie movie) {
        return new UserMovieListResponse(
                interaction.getId(),
                movie.getId(),
                movie.getTitle(),
                movie.getOriginalTitle(),
                movie.getReleaseYear(),
                mediaUrlBuilder.poster(movie.getPosterPath()),
                movie.getRating(),
                movie.getGenres(),
                movie.getDirector(),
                interaction.getStatus(),
                interaction.getStatus().displayLabel(),
                interaction.getRating(),
                interaction.getReview(),
                interaction.getUpdatedAt());
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
