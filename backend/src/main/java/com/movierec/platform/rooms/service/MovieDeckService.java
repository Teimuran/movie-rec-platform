package com.movierec.platform.rooms.service;

import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.recommendation.ImplicitTasteProfileService;
import com.movierec.platform.recommendation.RecommendationService;
import com.movierec.platform.recommendation.TasteProfile;
import com.movierec.platform.rooms.DeckSource;
import com.movierec.platform.rooms.entity.RoomSession;
import com.movierec.platform.rooms.entity.SessionMovieDeck;
import com.movierec.platform.rooms.entity.SessionParticipant;
import com.movierec.platform.rooms.repository.SessionMovieDeckRepository;
import com.movierec.platform.rooms.repository.SessionParticipantRepository;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Builds group decks using the four-stage pipeline:
 * participants -> group WATCHED blacklist -> mode-specific selection/scoring ->
 * ordered persistence. Algorithmic mode uses average + minimum Least Misery
 * scoring with host genre priority.
 */
@Service
@RequiredArgsConstructor
public class MovieDeckService {

    public static final int MAX_DECK_SIZE = 35;
    private static final double AVERAGE_WEIGHT = 0.6;
    private static final double MINIMUM_WEIGHT = 0.4;
    private static final double HOST_GENRE_BOOST = 0.10;

    private final SessionParticipantRepository participantRepository;
    private final SessionMovieDeckRepository deckRepository;
    private final UserMovieInteractionRepository interactionRepository;
    private final CachedMovieRepository movieRepository;
    private final ImplicitTasteProfileService tasteProfileService;
    private final RecommendationService recommendationService;

    @Transactional
    public int generateDeck(RoomSession session) {
        List<SessionParticipant> participants =
                participantRepository.findBySessionIdOrderByJoinedAtAsc(session.getId());
        Set<Long> watchedBlacklist = watchedBlacklist(participants);

        List<CachedMovie> selected = switch (session.getDeckSource()) {
            case COLLECTION -> collectionCandidates(session, watchedBlacklist);
            case TOP_RATED -> topRatedCandidates(session, watchedBlacklist);
            case ALGORITHMIC -> algorithmicCandidates(session, participants, watchedBlacklist);
        };

        deckRepository.deleteBySessionId(session.getId());

        List<SessionMovieDeck> deck = new ArrayList<>();
        for (int index = 0; index < selected.size(); index++) {
            deck.add(SessionMovieDeck.builder()
                    .sessionId(session.getId())
                    .movieId(selected.get(index).getId())
                    .sequenceOrder((short) (index + 1))
                    .build());
        }
        deckRepository.saveAllAndFlush(deck);
        return deck.size();
    }

    private Set<Long> watchedBlacklist(List<SessionParticipant> participants) {
        List<UUID> userIds = participants.stream().map(SessionParticipant::getUserId).toList();
        if (userIds.isEmpty()) {
            return Set.of();
        }
        return interactionRepository.findWatchedMovieIdsByUserIds(userIds);
    }

    private List<CachedMovie> collectionCandidates(RoomSession session, Set<Long> watched) {
        List<CachedMovie> franchise =
                movieRepository.findByCollectionIdOrderByReleaseYearAsc(session.getCollectionId());
        List<CachedMovie> unwatched = franchise.stream()
                .filter(movie -> !watched.contains(movie.getId()))
                .toList();
        List<CachedMovie> selected = unwatched.isEmpty() ? franchise : unwatched;
        return selected.stream().limit(MAX_DECK_SIZE).toList();
    }

    private List<CachedMovie> topRatedCandidates(RoomSession session, Set<Long> watched) {
        Comparator<CachedMovie> ratingOrder = Comparator
                .comparing((CachedMovie movie) -> ratingOrZero(movie.getRating()))
                .reversed()
                .thenComparing((CachedMovie movie) -> yearOrZero(movie.getReleaseYear()), Comparator.reverseOrder())
                .thenComparing(CachedMovie::getId);

        List<CachedMovie> unwatched = movieRepository.findAll().stream()
                .filter(movie -> !watched.contains(movie.getId()))
                .sorted(ratingOrder)
                .toList();
        List<String> filters = normalizedFilters(session);
        if (filters.isEmpty()) {
            return unwatched.stream().limit(MAX_DECK_SIZE).toList();
        }
        List<CachedMovie> filtered = unwatched.stream()
                .filter(movie -> matchesFilters(movie, filters))
                .toList();
        List<CachedMovie> selected = filtered.isEmpty() ? unwatched : filtered;
        return selected.stream().limit(MAX_DECK_SIZE).toList();
    }

    private List<CachedMovie> algorithmicCandidates(RoomSession session,
                                                     List<SessionParticipant> participants,
                                                     Set<Long> watched) {
        Map<UUID, TasteProfile> profiles = new HashMap<>();
        for (SessionParticipant participant : participants) {
            profiles.put(participant.getUserId(), tasteProfileService.buildProfile(participant.getUserId()));
        }

        List<String> filters = normalizedFilters(session);
        List<GroupCandidate> candidates = movieRepository.findAll().stream()
                .filter(movie -> !watched.contains(movie.getId()))
                .map(movie -> groupCandidate(movie, profiles, filters))
                .sorted(groupOrder(filters))
                .limit(MAX_DECK_SIZE)
                .toList();

        return candidates.stream().map(GroupCandidate::movie).toList();
    }

    private GroupCandidate groupCandidate(CachedMovie movie, Map<UUID, TasteProfile> profiles,
                                          List<String> filters) {
        double average = profiles.values().stream()
                .mapToDouble(profile -> recommendationService.contentScore(movie, profile))
                .average()
                .orElse(0.0);
        double minimum = profiles.values().stream()
                .mapToDouble(profile -> recommendationService.contentScore(movie, profile))
                .min()
                .orElse(0.0);
        boolean hostMatch = !filters.isEmpty() && matchesFilters(movie, filters);
        double score = AVERAGE_WEIGHT * average + MINIMUM_WEIGHT * minimum;
        if (hostMatch) {
            score += HOST_GENRE_BOOST;
        }
        return new GroupCandidate(movie, score, hostMatch);
    }

    private Comparator<GroupCandidate> groupOrder(List<String> filters) {
        Comparator<GroupCandidate> comparator = Comparator.comparingDouble(GroupCandidate::score).reversed();
        if (!filters.isEmpty()) {
            comparator = Comparator.comparing(GroupCandidate::hostMatch).reversed().thenComparing(comparator);
        }
        return comparator
                .thenComparing(candidate -> ratingOrZero(candidate.movie().getRating()), Comparator.reverseOrder())
                .thenComparing(candidate -> yearOrZero(candidate.movie().getReleaseYear()), Comparator.reverseOrder())
                .thenComparing(candidate -> candidate.movie().getId());
    }

    private boolean matchesFilters(CachedMovie movie, List<String> filters) {
        if (movie.getGenres() == null) {
            return false;
        }
        for (String genre : movie.getGenres()) {
            if (genre != null && filters.contains(genre.trim().toLowerCase(Locale.forLanguageTag("ru")))) {
                return true;
            }
        }
        return false;
    }

    private List<String> normalizedFilters(RoomSession session) {
        if (session.getGenreFilters() == null) {
            return List.of();
        }
        Set<String> filters = new LinkedHashSet<>();
        for (String filter : session.getGenreFilters()) {
            if (filter != null && !filter.isBlank()) {
                filters.add(filter.trim().toLowerCase(Locale.forLanguageTag("ru")));
            }
        }
        return List.copyOf(filters);
    }

    private double ratingOrZero(BigDecimal rating) {
        return rating == null ? 0.0 : rating.doubleValue();
    }

    private int yearOrZero(Short year) {
        return year == null ? 0 : year;
    }

    private record GroupCandidate(CachedMovie movie, double score, boolean hostMatch) {
    }
}
