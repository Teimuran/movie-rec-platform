package com.movierec.platform.recommendation;

import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import com.movierec.platform.recommendation.dto.RecommendationItemDto;
import com.movierec.platform.recommendation.dto.RecommendationResponse;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic hybrid content-based recommender:
 * 0.40 genre Jaccard + 0.25 director + 0.15 actors + 0.20 normalized rating.
 * No external HTTP calls are made; candidates come from PostgreSQL only.
 */
@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final double WEIGHT_GENRE = 0.40;
    private static final double WEIGHT_DIRECTOR = 0.25;
    private static final double WEIGHT_ACTORS = 0.15;
    private static final double WEIGHT_RATING = 0.20;

    private static final String COLD_START_MASTERPIECE = "Шедевр мирового кино (Топ рейтинга)";
    private static final String COLD_START_RECENT = "Высокооценённая новинка";
    private static final String COLD_START_FALLBACK = "Популярное кино из каталога";

    private final CachedMovieRepository movieRepository;
    private final UserMovieInteractionRepository interactionRepository;
    private final ImplicitTasteProfileService tasteProfileService;
    private final TmdbMediaUrlBuilder mediaUrlBuilder;

    @Transactional(readOnly = true)
    public RecommendationResponse recommend(UUID userId, int limit) {
        Set<Long> interactedMovieIds = interactionRepository.findInteractedMovieIdsByUserId(userId);
        List<CachedMovie> candidates = interactedMovieIds.isEmpty()
                ? movieRepository.findAll()
                : movieRepository.findByIdNotIn(interactedMovieIds);

        TasteProfile profile = tasteProfileService.buildProfile(userId);
        if (!profile.hasTasteData()) {
            return coldStart(candidates, limit);
        }

        Comparator<ScoredMovie> comparator = Comparator
                .comparingDouble(ScoredMovie::score).reversed();
        comparator = comparator.thenComparing(
                (ScoredMovie scored) -> ratingOrZero(scored.movie().getRating()), Comparator.reverseOrder());
        comparator = comparator.thenComparing(
                (ScoredMovie scored) -> yearOrZero(scored.movie().getReleaseYear()), Comparator.reverseOrder());
        comparator = comparator.thenComparing(scored -> scored.movie().getId());

        List<RecommendationItemDto> recommendations = candidates.stream()
                .map(movie -> score(movie, profile))
                .sorted(comparator)
                .limit(limit)
                .map(this::toDto)
                .toList();

        return new RecommendationResponse(recommendations, false);
    }

    private RecommendationResponse coldStart(List<CachedMovie> candidates, int limit) {
        List<RecommendationItemDto> result = new ArrayList<>();
        Set<Long> selected = new LinkedHashSet<>();

        candidates.stream()
                .filter(movie -> ratingOrZero(movie.getRating()) >= 8.0)
                .sorted(Comparator
                        .comparing((CachedMovie movie) -> ratingOrZero(movie.getRating()))
                        .reversed()
                        .thenComparing(CachedMovie::getId))
                .limit(10)
                .forEach(movie -> addColdStart(result, selected, movie, COLD_START_MASTERPIECE, limit));

        Comparator<CachedMovie> recentComparator = Comparator
                .comparingInt((CachedMovie movie) -> yearOrZero(movie.getReleaseYear()))
                .reversed()
                .thenComparing(Comparator.comparingDouble(
                        (CachedMovie movie) -> ratingOrZero(movie.getRating())).reversed())
                .thenComparing(CachedMovie::getId);

        candidates.stream()
                .filter(movie -> ratingOrZero(movie.getRating()) >= 7.5)
                .sorted(recentComparator)
                .forEach(movie -> addColdStart(result, selected, movie, COLD_START_RECENT, limit));

        Comparator<CachedMovie> fallbackComparator = Comparator
                .comparingDouble((CachedMovie movie) -> ratingOrZero(movie.getRating()))
                .reversed()
                .thenComparing(Comparator.comparingInt(
                        (CachedMovie movie) -> yearOrZero(movie.getReleaseYear())).reversed())
                .thenComparing(CachedMovie::getId);

        candidates.stream()
                .sorted(fallbackComparator)
                .forEach(movie -> addColdStart(result, selected, movie, COLD_START_FALLBACK, limit));

        return new RecommendationResponse(result, true);
    }

    private void addColdStart(List<RecommendationItemDto> result, Set<Long> selected,
                              CachedMovie movie, String reason, int limit) {
        if (result.size() >= limit || !selected.add(movie.getId())) {
            return;
        }
        result.add(toDto(movie, round4(normRating(movie.getRating())), reason));
    }

    /**
     * Public content score used by group Least Misery scoring. Returns the same
     * normalized hybrid value used by the personalized recommendation feed.
     */
    public double contentScore(CachedMovie movie, TasteProfile profile) {
        return score(movie, profile).score();
    }

    private ScoredMovie score(CachedMovie movie, TasteProfile profile) {
        Set<String> movieGenres = normalizeGenres(movie.getGenres());
        Set<String> userGenres = profile.favoriteGenres();

        Set<String> intersection = new LinkedHashSet<>(movieGenres);
        intersection.retainAll(userGenres);
        Set<String> union = new LinkedHashSet<>(movieGenres);
        union.addAll(userGenres);
        double genreSimilarity = union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();

        boolean directorMatch = directorMatches(movie.getDirector(), profile.favoriteDirectors());

        List<String> matchedActorNames = new ArrayList<>();
        if (movie.getTopCast() != null) {
            for (CastMemberPreviewDto actor : movie.getTopCast()) {
                if (actor.id() != null && profile.favoriteActorIds().contains(actor.id())) {
                    matchedActorNames.add(actor.name());
                }
            }
        }
        double actorMatch = Math.min(1.0, matchedActorNames.size() / 2.0);

        double score = WEIGHT_GENRE * genreSimilarity
                + WEIGHT_DIRECTOR * (directorMatch ? 1.0 : 0.0)
                + WEIGHT_ACTORS * actorMatch
                + WEIGHT_RATING * normRating(movie.getRating());

        return new ScoredMovie(
                movie,
                round4(score),
                intersection,
                directorMatch,
                matchedActorNames);
    }

    private RecommendationItemDto toDto(ScoredMovie scored) {
        return toDto(scored.movie(), scored.score(), matchReason(scored));
    }

    private RecommendationItemDto toDto(CachedMovie movie, double score, String reason) {
        return new RecommendationItemDto(
                movie.getId(),
                movie.getTitle(),
                movie.getOriginalTitle(),
                movie.getReleaseYear(),
                movie.getRating(),
                mediaUrlBuilder.poster(movie.getPosterPath()),
                movie.getGenres(),
                movie.getDirector(),
                score,
                reason);
    }

    private String matchReason(ScoredMovie scored) {
        List<String> parts = new ArrayList<>();
        if (scored.directorMatch()) {
            parts.add("Любимый режиссёр: " + scored.movie().getDirector());
        }
        if (!scored.matchedGenres().isEmpty()) {
            parts.add("Совпадение по жанрам: " + String.join(", ", scored.matchedGenres()));
        }
        if (!scored.matchedActorNames().isEmpty()) {
            parts.add("Любимые актёры: " + String.join(", ", scored.matchedActorNames()));
        }
        if (parts.isEmpty()) {
            parts.add("Высокий рейтинг и популярность");
        }
        return String.join(" • ", parts);
    }

    private boolean directorMatches(String movieDirector, Set<String> favoriteDirectors) {
        if (movieDirector == null || movieDirector.isBlank() || favoriteDirectors.isEmpty()) {
            return false;
        }
        for (String director : movieDirector.split(",")) {
            String candidate = director.trim();
            for (String favorite : favoriteDirectors) {
                if (favorite.equalsIgnoreCase(candidate)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Set<String> normalizeGenres(List<String> genres) {
        Set<String> result = new LinkedHashSet<>();
        if (genres != null) {
            genres.stream()
                    .filter(genre -> genre != null && !genre.isBlank())
                    .map(genre -> genre.trim().toLowerCase(Locale.forLanguageTag("ru")))
                    .forEach(result::add);
        }
        return result;
    }

    private double normRating(BigDecimal rating) {
        if (rating == null) {
            return 0.0;
        }
        double value = rating.doubleValue() / 10.0;
        return Math.max(0.0, Math.min(1.0, value));
    }

    private double ratingOrZero(BigDecimal rating) {
        return rating == null ? 0.0 : rating.doubleValue();
    }

    private int yearOrZero(Short year) {
        return year == null ? 0 : year;
    }

    private double round4(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    private record ScoredMovie(
            CachedMovie movie,
            double score,
            Set<String> matchedGenres,
            boolean directorMatch,
            List<String> matchedActorNames
    ) {
    }
}
