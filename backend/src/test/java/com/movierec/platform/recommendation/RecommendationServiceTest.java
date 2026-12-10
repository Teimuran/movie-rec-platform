package com.movierec.platform.recommendation;

import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import com.movierec.platform.recommendation.dto.RecommendationItemDto;
import com.movierec.platform.recommendation.dto.RecommendationResponse;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private CachedMovieRepository movieRepository;

    @Mock
    private UserMovieInteractionRepository interactionRepository;

    @Mock
    private ImplicitTasteProfileService tasteProfileService;

    private RecommendationService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationService(
                movieRepository,
                interactionRepository,
                tasteProfileService,
                new TmdbMediaUrlBuilder("https://image.tmdb.org/t/p/"));
    }

    @Test
    void computesExactHybridScoreWithGenreDirectorActorsAndRating() {
        TasteProfile profile = new TasteProfile(
                Set.of("фантастика", "драма"),
                Set.of("Кристофер Нолан"),
                Set.of(10297L, 1813L),
                1);
        when(interactionRepository.findInteractedMovieIdsByUserId(USER_ID)).thenReturn(Set.of(9999L));
        when(movieRepository.findByIdNotIn(Set.of(9999L))).thenReturn(List.of(
                movie(157336L, "Интерстеллар", "Кристофер Нолан", new BigDecimal("8.6"),
                        List.of("фантастика", "драма", "приключения"),
                        List.of(actor(10297L, "Мэттью Макконахи"), actor(1813L, "Энн Хэтэуэй"))),
                movie(1L, "Другое кино", "Другой режиссёр", new BigDecimal("6.0"),
                        List.of("комедия"), List.of(actor(999L, "Другой актёр")))));
        when(tasteProfileService.buildProfile(USER_ID)).thenReturn(profile);

        RecommendationResponse response = service.recommend(USER_ID, 10);

        assertThat(response.coldStart()).isFalse();
        assertThat(response.recommendations()).hasSize(2);
        RecommendationItemDto first = response.recommendations().get(0);
        assertThat(first.id()).isEqualTo(157336L);
        // 0.40 * (2/3) + 0.25 + 0.15 * (2/2) + 0.20 * 0.86 = 0.8387
        assertThat(first.matchScore()).isEqualTo(0.8387);
        assertThat(first.matchReason())
                .contains("Любимый режиссёр: Кристофер Нолан")
                .contains("Совпадение по жанрам: фантастика, драма")
                .contains("Любимые актёры: Мэттью Макконахи, Энн Хэтэуэй");
        verify(movieRepository).findByIdNotIn(Set.of(9999L));
    }

    @Test
    void coldStartBuildsBalancedTopAndRecentMix() {
        when(interactionRepository.findInteractedMovieIdsByUserId(USER_ID)).thenReturn(Set.of());
        when(movieRepository.findAll()).thenReturn(List.of(
                movie(1L, "Шедевр", "Режиссёр", new BigDecimal("9.0"), List.of("драма"), List.of()),
                movie(2L, "Новинка", "Режиссёр", new BigDecimal("7.9"), List.of("драма"), List.of()),
                movie(3L, "Среднее", "Режиссёр", new BigDecimal("7.0"), List.of("драма"), List.of())));
        when(tasteProfileService.buildProfile(USER_ID)).thenReturn(new TasteProfile(Set.of(), Set.of(), Set.of(), 0));

        RecommendationResponse response = service.recommend(USER_ID, 3);

        assertThat(response.coldStart()).isTrue();
        assertThat(response.recommendations()).hasSize(3);
        assertThat(response.recommendations().get(0).matchReason())
                .isEqualTo("Шедевр мирового кино (Топ рейтинга)");
        assertThat(response.recommendations().get(1).matchReason())
                .isEqualTo("Высокооценённая новинка");
        assertThat(response.recommendations().get(2).matchReason())
                .isEqualTo("Популярное кино из каталога");
    }

    @Test
    void alreadyInteractedMoviesAreExcludedThroughRepositoryQuery() {
        when(interactionRepository.findInteractedMovieIdsByUserId(USER_ID)).thenReturn(Set.of(10L, 20L));
        when(movieRepository.findByIdNotIn(Set.of(10L, 20L))).thenReturn(List.of(
                movie(30L, "Кандидат", "Кристофер Нолан", new BigDecimal("8.0"),
                        List.of("драма"), List.of())));
        when(tasteProfileService.buildProfile(USER_ID)).thenReturn(new TasteProfile(
                Set.of("драма"), Set.of("Кристофер Нолан"), Set.of(), 1));

        RecommendationResponse response = service.recommend(USER_ID, 10);

        assertThat(response.recommendations()).extracting(RecommendationItemDto::id).containsExactly(30L);
        verify(movieRepository).findByIdNotIn(Set.of(10L, 20L));
    }

    private CachedMovie movie(Long id, String title, String director, BigDecimal rating,
                              List<String> genres, List<CastMemberPreviewDto> cast) {
        return CachedMovie.builder()
                .id(id)
                .title(title)
                .originalTitle(title)
                .releaseYear((short) 2020)
                .rating(rating)
                .director(director)
                .genres(genres)
                .topCast(cast)
                .posterPath("/poster.jpg")
                .build();
    }

    private CastMemberPreviewDto actor(Long id, String name) {
        return new CastMemberPreviewDto(id, name, "Роль", "/photo.jpg");
    }
}
