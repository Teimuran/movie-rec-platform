package com.movierec.platform.tracking;

import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.service.MovieCatalogService;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import com.movierec.platform.tracking.dto.UserMovieListRequest;
import com.movierec.platform.tracking.dto.UserMovieListResponse;
import com.movierec.platform.tracking.exception.MovieNotInListException;
import com.movierec.platform.tracking.service.UserMovieListService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserMovieListServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final long MOVIE_ID = 157336L;

    @Mock
    private UserMovieInteractionRepository interactionRepository;

    @Mock
    private MovieReviewRepository reviewRepository;

    @Mock
    private CachedMovieRepository movieRepository;

    @Mock
    private MovieCatalogService movieCatalogService;

    private UserMovieListService service;

    @BeforeEach
    void setUp() {
        service = new UserMovieListService(
                interactionRepository,
                reviewRepository,
                movieRepository,
                movieCatalogService,
                new TmdbMediaUrlBuilder("https://image.tmdb.org/t/p/"));
    }

    @Test
    void createsInteractionAndSynchronizedReview() {
        CachedMovie movie = movie();
        when(movieRepository.findById(MOVIE_ID)).thenReturn(Optional.of(movie));
        when(interactionRepository.findByUserIdAndMovieId(USER_ID, MOVIE_ID)).thenReturn(Optional.empty());
        when(interactionRepository.saveAndFlush(any(UserMovieInteraction.class))).thenAnswer(invocation -> {
            UserMovieInteraction interaction = invocation.getArgument(0);
            interaction.setId(UUID.randomUUID());
            interaction.setUpdatedAt(Instant.now());
            return interaction;
        });
        when(reviewRepository.findFirstByUserIdAndMovieIdOrderByCreatedAtDesc(USER_ID, MOVIE_ID))
                .thenReturn(Optional.empty());

        UserMovieListResponse response = service.upsert(USER_ID, new UserMovieListRequest(
                MOVIE_ID, MovieListStatus.WATCHED, (short) 10, "Шедевр"));

        assertThat(response.status()).isEqualTo(MovieListStatus.WATCHED);
        assertThat(response.statusLabel()).isEqualTo("Просмотрено");
        assertThat(response.userRating()).isEqualTo((short) 10);
        assertThat(response.posterUrl()).startsWith("https://image.tmdb.org/t/p/w500/");

        ArgumentCaptor<MovieReview> reviewCaptor = ArgumentCaptor.forClass(MovieReview.class);
        verify(reviewRepository).save(reviewCaptor.capture());
        assertThat(reviewCaptor.getValue().getContent()).isEqualTo("Шедевр");
        assertThat(reviewCaptor.getValue().getRating()).isEqualTo((short) 10);
    }

    @Test
    void updatePreservesOmittedRatingAndReview() {
        CachedMovie movie = movie();
        UserMovieInteraction existing = UserMovieInteraction.builder()
                .id(UUID.randomUUID())
                .userId(USER_ID)
                .movieId(MOVIE_ID)
                .status(MovieListStatus.WATCHING_LATER)
                .rating((short) 8)
                .review("Старая заметка")
                .updatedAt(Instant.now())
                .build();
        when(movieRepository.findById(MOVIE_ID)).thenReturn(Optional.of(movie));
        when(interactionRepository.findByUserIdAndMovieId(USER_ID, MOVIE_ID)).thenReturn(Optional.of(existing));
        when(interactionRepository.saveAndFlush(existing)).thenReturn(existing);

        UserMovieListResponse response = service.upsert(USER_ID, new UserMovieListRequest(
                MOVIE_ID, MovieListStatus.FAVORITE, null, null));

        assertThat(response.status()).isEqualTo(MovieListStatus.FAVORITE);
        assertThat(response.statusLabel()).isEqualTo("Любимое");
        assertThat(response.userRating()).isEqualTo((short) 8);
        assertThat(response.review()).isEqualTo("Старая заметка");
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void deleteMissingInteractionThrowsNotFound() {
        when(interactionRepository.findByUserIdAndMovieId(USER_ID, MOVIE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(USER_ID, MOVIE_ID))
                .isInstanceOf(MovieNotInListException.class);
    }

    @Test
    void getListsFiltersAndMapsMovies() {
        UserMovieInteraction interaction = UserMovieInteraction.builder()
                .id(UUID.randomUUID())
                .userId(USER_ID)
                .movieId(MOVIE_ID)
                .status(MovieListStatus.FAVORITE)
                .rating((short) 10)
                .updatedAt(Instant.now())
                .build();
        when(interactionRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(USER_ID, MovieListStatus.FAVORITE))
                .thenReturn(List.of(interaction));
        when(movieRepository.findAllById(List.of(MOVIE_ID))).thenReturn(List.of(movie()));

        List<UserMovieListResponse> lists = service.getLists(USER_ID, MovieListStatus.FAVORITE);

        assertThat(lists).hasSize(1);
        assertThat(lists.get(0).statusLabel()).isEqualTo("Любимое");
        assertThat(lists.get(0).title()).isEqualTo("Интерстеллар");
    }

    private CachedMovie movie() {
        return CachedMovie.builder()
                .id(MOVIE_ID)
                .title("Интерстеллар")
                .originalTitle("Interstellar")
                .releaseYear((short) 2014)
                .rating(new BigDecimal("8.6"))
                .posterPath("/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg")
                .director("Кристофер Нолан")
                .genres(List.of("фантастика", "драма"))
                .build();
    }
}
