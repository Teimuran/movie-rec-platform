package com.movierec.platform.rooms;

import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.recommendation.ImplicitTasteProfileService;
import com.movierec.platform.recommendation.RecommendationService;
import com.movierec.platform.recommendation.TasteProfile;
import com.movierec.platform.rooms.entity.RoomSession;
import com.movierec.platform.rooms.entity.SessionMovieDeck;
import com.movierec.platform.rooms.entity.SessionParticipant;
import com.movierec.platform.rooms.repository.SessionMovieDeckRepository;
import com.movierec.platform.rooms.repository.SessionParticipantRepository;
import com.movierec.platform.rooms.service.MovieDeckService;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovieDeckServiceTest {

    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final UUID HOST_ID = UUID.randomUUID();
    private static final UUID FRIEND_ID = UUID.randomUUID();

    @Mock
    private SessionParticipantRepository participantRepository;

    @Mock
    private SessionMovieDeckRepository deckRepository;

    @Mock
    private UserMovieInteractionRepository interactionRepository;

    @Mock
    private CachedMovieRepository movieRepository;

    @Mock
    private ImplicitTasteProfileService tasteProfileService;

    @Mock
    private RecommendationService recommendationService;

    private MovieDeckService service;

    @BeforeEach
    void setUp() {
        service = new MovieDeckService(
                participantRepository,
                deckRepository,
                interactionRepository,
                movieRepository,
                tasteProfileService,
                recommendationService);
        lenient().when(deckRepository.saveAllAndFlush(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void collectionDeckExcludesWatchedAndPreservesReleaseOrder() {
        RoomSession room = room(DeckSource.COLLECTION, 119L, List.of());
        participants();
        when(interactionRepository.findWatchedMovieIdsByUserIds(any()))
                .thenReturn(Set.of(121L));
        CachedMovie first = movie(120L, "Братство Кольца", 2001, "9.0", List.of("фэнтези"));
        CachedMovie second = movie(121L, "Две крепости", 2002, "8.5", List.of("фэнтези"));
        CachedMovie third = movie(122L, "Возвращение короля", 2003, "8.8", List.of("фэнтези"));
        when(movieRepository.findByCollectionIdOrderByReleaseYearAsc(119L))
                .thenReturn(List.of(first, second, third));

        int size = service.generateDeck(room);

        assertThat(size).isEqualTo(2);
        List<SessionMovieDeck> deck = capturedDeck();
        assertThat(deck).extracting(SessionMovieDeck::getMovieId).containsExactly(120L, 122L);
        assertThat(deck).extracting(SessionMovieDeck::getSequenceOrder).containsExactly((short) 1, (short) 2);
        verify(deckRepository).deleteBySessionId(SESSION_ID);
    }

    @Test
    void collectionFallsBackToFullFranchiseWhenEverythingWasWatched() {
        RoomSession room = room(DeckSource.COLLECTION, 119L, List.of());
        participants();
        when(interactionRepository.findWatchedMovieIdsByUserIds(any())).thenReturn(Set.of(120L, 121L));
        when(movieRepository.findByCollectionIdOrderByReleaseYearAsc(119L)).thenReturn(List.of(
                movie(120L, "Первый", 2001, "8.0", List.of("фэнтези")),
                movie(121L, "Второй", 2002, "8.1", List.of("фэнтези"))));

        int size = service.generateDeck(room);

        assertThat(size).isEqualTo(2);
        assertThat(capturedDeck()).hasSize(2);
    }

    @Test
    void algorithmicDeckPrioritizesHostGenreAndExcludesWatched() {
        RoomSession room = room(DeckSource.ALGORITHMIC, null, List.of("фантастика"));
        participants();
        when(interactionRepository.findWatchedMovieIdsByUserIds(any())).thenReturn(Set.of(4L));
        CachedMovie matching = movie(1L, "Фантастика", 2014, "9.0", List.of("фантастика", "драма"));
        CachedMovie comedy = movie(2L, "Комедия", 2020, "9.5", List.of("комедия"));
        CachedMovie anotherMatch = movie(3L, "Ещё фантастика", 2018, "7.5", List.of("фантастика"));
        CachedMovie watched = movie(4L, "Просмотрено", 2021, "9.9", List.of("фантастика"));
        when(movieRepository.findAll()).thenReturn(List.of(matching, comedy, anotherMatch, watched));
        when(tasteProfileService.buildProfile(HOST_ID)).thenReturn(
                new TasteProfile(Set.of("фантастика"), Set.of(), Set.of(), 1));
        when(tasteProfileService.buildProfile(FRIEND_ID)).thenReturn(
                new TasteProfile(Set.of("драма"), Set.of(), Set.of(), 1));
        lenient().when(recommendationService.contentScore(any(CachedMovie.class), any(TasteProfile.class)))
                .thenAnswer(invocation -> {
                    CachedMovie movie = invocation.getArgument(0);
                    return movie.getId() == 1L ? 0.8 : movie.getId() == 2L ? 0.9 : 0.4;
                });

        int size = service.generateDeck(room);

        assertThat(size).isEqualTo(3);
        List<Long> ids = capturedDeck().stream().map(SessionMovieDeck::getMovieId).toList();
        assertThat(ids).doesNotContain(4L);
        assertThat(ids).containsExactly(1L, 3L, 2L);
    }

    @Test
    void topRatedDeckAppliesGenreFiltersAndExcludesWatched() {
        RoomSession room = room(DeckSource.TOP_RATED, null, List.of("драма"));
        participants();
        when(interactionRepository.findWatchedMovieIdsByUserIds(any())).thenReturn(Set.of(3L));
        when(movieRepository.findAll()).thenReturn(List.of(
                movie(1L, "Драма", 2020, "9.0", List.of("драма")),
                movie(2L, "Комедия", 2024, "9.5", List.of("комедия")),
                movie(3L, "Просмотрено", 2023, "9.8", List.of("драма"))));

        int size = service.generateDeck(room);

        assertThat(size).isEqualTo(1);
        assertThat(capturedDeck().get(0).getMovieId()).isEqualTo(1L);
    }

    @Test
    void algorithmicDeckNeverExceedsMaximumSize() {
        RoomSession room = room(DeckSource.ALGORITHMIC, null, List.of());
        participants();
        when(interactionRepository.findWatchedMovieIdsByUserIds(any())).thenReturn(Set.of());
        List<CachedMovie> many = new ArrayList<>();
        for (long id = 1; id <= 45; id++) {
            many.add(movie(id, "Фильм " + id, 2000 + (int) id % 20,
                    String.valueOf(7.0 + (id % 20) / 10.0), List.of("драма")));
        }
        when(movieRepository.findAll()).thenReturn(many);
        when(tasteProfileService.buildProfile(HOST_ID)).thenReturn(new TasteProfile(Set.of(), Set.of(), Set.of(), 0));
        when(tasteProfileService.buildProfile(FRIEND_ID)).thenReturn(new TasteProfile(Set.of(), Set.of(), Set.of(), 0));
        lenient().when(recommendationService.contentScore(any(CachedMovie.class), any(TasteProfile.class)))
                .thenReturn(0.5);

        int size = service.generateDeck(room);

        assertThat(size).isEqualTo(MovieDeckService.MAX_DECK_SIZE);
        assertThat(capturedDeck()).hasSize(MovieDeckService.MAX_DECK_SIZE);
    }

    private void participants() {
        when(participantRepository.findBySessionIdOrderByJoinedAtAsc(SESSION_ID)).thenReturn(List.of(
                SessionParticipant.builder().id(UUID.randomUUID()).sessionId(SESSION_ID)
                        .userId(HOST_ID).joinedAt(Instant.now()).build(),
                SessionParticipant.builder().id(UUID.randomUUID()).sessionId(SESSION_ID)
                        .userId(FRIEND_ID).joinedAt(Instant.now()).build()));
    }

    private RoomSession room(DeckSource source, Long collectionId, List<String> filters) {
        return RoomSession.builder()
                .id(SESSION_ID)
                .pinCode("K7B2")
                .hostUserId(HOST_ID)
                .deckSource(source)
                .collectionId(collectionId)
                .genreFilters(filters)
                .status(RoomSessionStatus.ACTIVE)
                .expiresAt(Instant.now().plusSeconds(7200))
                .build();
    }

    private CachedMovie movie(Long id, String title, int year, String rating, List<String> genres) {
        return CachedMovie.builder()
                .id(id)
                .title(title)
                .originalTitle(title)
                .releaseYear((short) year)
                .rating(new BigDecimal(rating))
                .genres(genres)
                .build();
    }

    @SuppressWarnings("unchecked")
    private List<SessionMovieDeck> capturedDeck() {
        ArgumentCaptor<List<SessionMovieDeck>> captor = ArgumentCaptor.forClass(List.class);
        verify(deckRepository).saveAllAndFlush(captor.capture());
        return captor.getValue();
    }
}
