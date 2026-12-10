package com.movierec.platform.recommendation;

import java.util.Set;

/**
 * Implicit taste profile derived only from positive interactions and onboarding
 * genres. There are intentionally no manual person subscriptions.
 */
public record TasteProfile(
        Set<String> favoriteGenres,
        Set<String> favoriteDirectors,
        Set<Long> favoriteActorIds,
        int positiveInteractionCount
) {

    public TasteProfile {
        favoriteGenres = favoriteGenres == null ? Set.of() : Set.copyOf(favoriteGenres);
        favoriteDirectors = favoriteDirectors == null ? Set.of() : Set.copyOf(favoriteDirectors);
        favoriteActorIds = favoriteActorIds == null ? Set.of() : Set.copyOf(favoriteActorIds);
    }

    public boolean hasTasteData() {
        return positiveInteractionCount > 0
                || !favoriteGenres.isEmpty()
                || !favoriteDirectors.isEmpty()
                || !favoriteActorIds.isEmpty();
    }
}
