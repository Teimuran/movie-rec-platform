package com.movierec.platform.tracking.dto;

import java.util.List;

public record OnboardingGenresResponse(
        List<String> preferredGenres,
        String message
) {

    public OnboardingGenresResponse {
        preferredGenres = preferredGenres == null ? List.of() : List.copyOf(preferredGenres);
    }
}
