package com.movierec.platform.recommendation;

import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.tracking.MovieListStatus;
import com.movierec.platform.tracking.UserMovieInteraction;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImplicitTasteProfileServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMovieInteractionRepository interactionRepository;

    @Mock
    private CachedMovieRepository movieRepository;

    @InjectMocks
    private ImplicitTasteProfileService service;

    @Test
    void combinesOnboardingGenresWithPositiveMovies() {
        User user = User.builder()
                .id(USER_ID)
                .preferredGenres(List.of("Фантастика", "драма"))
                .build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        UserMovieInteraction interstellar = interaction(157336L);
        UserMovieInteraction inception = interaction(27205L);
        when(interactionRepository.findPositiveInteractionsByUserId(USER_ID))
                .thenReturn(List.of(interstellar, inception));

        CachedMovie interstellarMovie = movie(157336L, List.of("фантастика", "драма", "приключения"),
                "Кристофер Нолан", List.of(10297L, 1813L));
        CachedMovie inceptionMovie = movie(27205L, List.of("фантастика", "боевик", "триллер"),
                "Кристофер Нолан", List.of(6193L, 2524L));
        when(movieRepository.findAllById(List.of(157336L, 27205L)))
                .thenReturn(List.of(interstellarMovie, inceptionMovie));

        TasteProfile profile = service.buildProfile(USER_ID);

        assertThat(profile.favoriteGenres())
                .contains("фантастика", "драма", "приключения", "боевик", "триллер");
        assertThat(profile.favoriteDirectors()).containsExactly("Кристофер Нолан");
        assertThat(profile.favoriteActorIds()).contains(10297L, 1813L, 6193L, 2524L);
        assertThat(profile.positiveInteractionCount()).isEqualTo(2);
        assertThat(profile.hasTasteData()).isTrue();
    }

    @Test
    void onboardingGenresAloneProvideTasteData() {
        User user = User.builder()
                .id(USER_ID)
                .preferredGenres(List.of("триллер"))
                .build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(interactionRepository.findPositiveInteractionsByUserId(USER_ID)).thenReturn(List.of());
        when(movieRepository.findAllById(List.of())).thenReturn(List.of());

        TasteProfile profile = service.buildProfile(USER_ID);

        assertThat(profile.favoriteGenres()).containsExactly("триллер");
        assertThat(profile.favoriteDirectors()).isEmpty();
        assertThat(profile.favoriteActorIds()).isEmpty();
        assertThat(profile.positiveInteractionCount()).isZero();
        assertThat(profile.hasTasteData()).isTrue();
    }

    private UserMovieInteraction interaction(Long movieId) {
        return UserMovieInteraction.builder()
                .id(UUID.randomUUID())
                .userId(USER_ID)
                .movieId(movieId)
                .status(MovieListStatus.FAVORITE)
                .rating((short) 10)
                .updatedAt(Instant.now())
                .build();
    }

    private CachedMovie movie(Long id, List<String> genres, String director, List<Long> actorIds) {
        List<CastMemberPreviewDto> cast = actorIds.stream()
                .map(actorId -> new CastMemberPreviewDto(actorId, "Актёр " + actorId, "Роль", "/photo.jpg"))
                .toList();
        return CachedMovie.builder()
                .id(id)
                .title("Фильм " + id)
                .genres(genres)
                .director(director)
                .topCast(cast)
                .build();
    }
}
