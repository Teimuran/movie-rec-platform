package com.movierec.platform.tracking;

import com.movierec.platform.tracking.dto.OnboardingGenresResponse;
import com.movierec.platform.tracking.exception.InvalidOnboardingGenresException;
import com.movierec.platform.tracking.service.OnboardingGenreService;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OnboardingGenreServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OnboardingGenreService service;

    @Test
    void normalizesLowercasesAndDeduplicatesGenres() {
        User user = User.builder().id(USER_ID).preferredGenres(new ArrayList<>()).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        OnboardingGenresResponse response = service.updateGenres(
                USER_ID, List.of(" Фантастика ", "ДРАМА", "фантастика"));

        assertThat(response.preferredGenres()).containsExactly("фантастика", "драма");
        assertThat(response.message()).isEqualTo("Любимые жанры успешно сохранены");
        assertThat(user.getPreferredGenres()).containsExactly("фантастика", "драма");
    }

    @Test
    void rejectsBlankOrEmptyGenreLists() {
        assertThatThrownBy(() -> service.updateGenres(USER_ID, List.of()))
                .isInstanceOf(InvalidOnboardingGenresException.class);
        assertThatThrownBy(() -> service.updateGenres(USER_ID, List.of("  ")))
                .isInstanceOf(InvalidOnboardingGenresException.class);
    }

    @Test
    void returnsStoredGenres() {
        User user = User.builder()
                .id(USER_ID)
                .preferredGenres(new ArrayList<>(List.of("триллер", "драма")))
                .build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        OnboardingGenresResponse response = service.getGenres(USER_ID);

        assertThat(response.preferredGenres()).containsExactly("триллер", "драма");
        assertThat(response.message()).isNull();
    }
}
