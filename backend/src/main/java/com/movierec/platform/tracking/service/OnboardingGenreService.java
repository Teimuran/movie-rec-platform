package com.movierec.platform.tracking.service;

import com.movierec.platform.tracking.dto.OnboardingGenresResponse;
import com.movierec.platform.tracking.exception.InvalidOnboardingGenresException;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserNotFoundException;
import com.movierec.platform.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Cold-start onboarding: stores favorite genres as a normalized Russian JSONB
 * array on the user row.
 */
@Service
@RequiredArgsConstructor
public class OnboardingGenreService {

    private static final String SAVED_MESSAGE = "Любимые жанры успешно сохранены";

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public OnboardingGenresResponse getGenres(UUID userId) {
        User user = findUser(userId);
        return new OnboardingGenresResponse(user.getPreferredGenres(), null);
    }

    @Transactional
    public OnboardingGenresResponse updateGenres(UUID userId, List<String> genres) {
        List<String> normalized = normalize(genres);
        if (normalized.isEmpty()) {
            throw new InvalidOnboardingGenresException();
        }

        User user = findUser(userId);
        user.setPreferredGenres(normalized);
        userRepository.save(user);
        return new OnboardingGenresResponse(normalized, SAVED_MESSAGE);
    }

    private List<String> normalize(List<String> genres) {
        if (genres == null) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String genre : genres) {
            if (genre != null) {
                String value = genre.trim().toLowerCase(Locale.forLanguageTag("ru"));
                if (!value.isBlank()) {
                    unique.add(value);
                }
            }
        }
        return List.copyOf(unique);
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
    }
}
