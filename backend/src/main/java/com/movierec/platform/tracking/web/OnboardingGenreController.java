package com.movierec.platform.tracking.web;

import com.movierec.platform.security.CustomUserPrincipal;
import com.movierec.platform.tracking.dto.OnboardingGenresRequest;
import com.movierec.platform.tracking.dto.OnboardingGenresResponse;
import com.movierec.platform.tracking.service.OnboardingGenreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/onboarding-genres")
@RequiredArgsConstructor
public class OnboardingGenreController {

    private final OnboardingGenreService onboardingGenreService;

    @GetMapping
    public ResponseEntity<OnboardingGenresResponse> getGenres(
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(onboardingGenreService.getGenres(principal.getId()));
    }

    @PutMapping
    public ResponseEntity<OnboardingGenresResponse> updateGenres(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody OnboardingGenresRequest request) {
        return ResponseEntity.ok(onboardingGenreService.updateGenres(
                principal.getId(), request.preferredGenres()));
    }
}
