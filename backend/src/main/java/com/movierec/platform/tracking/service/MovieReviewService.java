package com.movierec.platform.tracking.service;

import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.service.MovieCatalogService;
import com.movierec.platform.tracking.MovieReview;
import com.movierec.platform.tracking.MovieReviewRepository;
import com.movierec.platform.tracking.UserMovieInteraction;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import com.movierec.platform.tracking.dto.MovieReviewRequest;
import com.movierec.platform.tracking.dto.MovieReviewResponse;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserNotFoundException;
import com.movierec.platform.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Public detailed reviews. A new review optionally synchronizes the user's
 * short personal note and rating when an interaction already exists.
 */
@Service
@RequiredArgsConstructor
public class MovieReviewService {

    private final MovieReviewRepository reviewRepository;
    private final UserMovieInteractionRepository interactionRepository;
    private final CachedMovieRepository movieRepository;
    private final UserRepository userRepository;
    private final MovieCatalogService movieCatalogService;

    @Transactional
    public List<MovieReviewResponse> getReviews(long movieId) {
        ensureMovieExists(movieId);
        List<MovieReview> reviews = reviewRepository.findByMovieIdOrderByCreatedAtDesc(movieId);
        Set<UUID> userIds = reviews.stream().map(MovieReview::getUserId).collect(Collectors.toSet());
        Map<UUID, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return reviews.stream()
                .map(review -> toResponse(review, users.get(review.getUserId())))
                .toList();
    }

    @Transactional
    public MovieReviewResponse createReview(UUID userId, long movieId, MovieReviewRequest request) {
        ensureMovieExists(movieId);
        User user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        MovieReview review = MovieReview.builder()
                .userId(userId)
                .movieId(movieId)
                .content(request.content().trim())
                .rating(request.rating())
                .createdAt(Instant.now())
                .build();
        MovieReview saved = reviewRepository.saveAndFlush(review);

        interactionRepository.findByUserIdAndMovieId(userId, movieId).ifPresent(interaction -> {
            interaction.setReview(saved.getContent());
            if (request.rating() != null) {
                interaction.setRating(request.rating());
            }
            interaction.setUpdatedAt(Instant.now());
            interactionRepository.save(interaction);
        });

        return toResponse(saved, user);
    }

    private void ensureMovieExists(long movieId) {
        if (!movieRepository.existsById(movieId)) {
            // Hydrates from TMDB if configured; throws MovieNotFoundException otherwise.
            movieCatalogService.getMovie(movieId);
        }
    }

    private MovieReviewResponse toResponse(MovieReview review, User user) {
        return new MovieReviewResponse(
                review.getId(),
                review.getMovieId(),
                review.getUserId(),
                user == null ? "Пользователь" : user.getNickname(),
                review.getRating(),
                review.getContent(),
                review.getCreatedAt());
    }
}
