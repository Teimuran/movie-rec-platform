package com.movierec.platform.recommendation;

import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.tracking.UserMovieInteraction;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserNotFoundException;
import com.movierec.platform.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Extracts the implicit taste profile from ratings >= 8 / FAVORITE interactions
 * and from the user's onboarding genres. No person-follow tables are involved.
 */
@Service
@RequiredArgsConstructor
public class ImplicitTasteProfileService {

    private static final int TOP_ACTORS_PER_MOVIE = 5;

    private final UserRepository userRepository;
    private final UserMovieInteractionRepository interactionRepository;
    private final CachedMovieRepository movieRepository;

    @Transactional(readOnly = true)
    public TasteProfile buildProfile(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        Set<String> favoriteGenres = new LinkedHashSet<>();
        if (user.getPreferredGenres() != null) {
            user.getPreferredGenres().stream()
                    .filter(genre -> genre != null && !genre.isBlank())
                    .map(this::normalizeGenre)
                    .forEach(favoriteGenres::add);
        }

        Set<String> favoriteDirectors = new LinkedHashSet<>();
        Set<Long> favoriteActors = new LinkedHashSet<>();

        List<UserMovieInteraction> positive =
                interactionRepository.findPositiveInteractionsByUserId(userId);
        List<Long> movieIds = positive.stream()
                .map(UserMovieInteraction::getMovieId)
                .distinct()
                .toList();
        Map<Long, CachedMovie> movies = movieRepository.findAllById(movieIds).stream()
                .collect(Collectors.toMap(CachedMovie::getId, Function.identity()));

        for (UserMovieInteraction interaction : positive) {
            CachedMovie movie = movies.get(interaction.getMovieId());
            if (movie == null) {
                continue;
            }
            if (movie.getGenres() != null) {
                movie.getGenres().stream()
                        .filter(genre -> genre != null && !genre.isBlank())
                        .map(this::normalizeGenre)
                        .forEach(favoriteGenres::add);
            }
            addDirectors(favoriteDirectors, movie.getDirector());
            if (movie.getTopCast() != null) {
                movie.getTopCast().stream()
                        .limit(TOP_ACTORS_PER_MOVIE)
                        .map(CastMemberPreviewDto::id)
                        .filter(id -> id != null)
                        .forEach(favoriteActors::add);
            }
        }

        return new TasteProfile(favoriteGenres, favoriteDirectors, favoriteActors, positive.size());
    }

    private void addDirectors(Set<String> favoriteDirectors, String directorField) {
        if (directorField == null || directorField.isBlank()) {
            return;
        }
        for (String director : directorField.split(",")) {
            String value = director.trim();
            if (!value.isBlank()) {
                favoriteDirectors.add(value);
            }
        }
    }

    private String normalizeGenre(String genre) {
        return genre.trim().toLowerCase(Locale.forLanguageTag("ru"));
    }
}
