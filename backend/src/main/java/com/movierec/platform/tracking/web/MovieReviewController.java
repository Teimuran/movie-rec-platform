package com.movierec.platform.tracking.web;

import com.movierec.platform.security.CustomUserPrincipal;
import com.movierec.platform.tracking.dto.MovieReviewRequest;
import com.movierec.platform.tracking.dto.MovieReviewResponse;
import com.movierec.platform.tracking.service.MovieReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/movies/{movieId:\\d+}/reviews")
@RequiredArgsConstructor
@Validated
public class MovieReviewController {

    private final MovieReviewService movieReviewService;

    @GetMapping
    public ResponseEntity<List<MovieReviewResponse>> getReviews(
            @PathVariable @Positive(message = "Идентификатор фильма должен быть положительным") long movieId) {
        return ResponseEntity.ok(movieReviewService.getReviews(movieId));
    }

    @PostMapping
    public ResponseEntity<MovieReviewResponse> createReview(
            @PathVariable @Positive(message = "Идентификатор фильма должен быть положительным") long movieId,
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody MovieReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movieReviewService.createReview(principal.getId(), movieId, request));
    }
}
