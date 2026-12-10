package com.movierec.platform.catalog.web;

import com.movierec.platform.catalog.dto.MovieCreditsDto;
import com.movierec.platform.catalog.dto.MovieDetailsDto;
import com.movierec.platform.catalog.dto.MovieImagesDto;
import com.movierec.platform.catalog.dto.MovieSummaryDto;
import com.movierec.platform.catalog.dto.PagedResponse;
import com.movierec.platform.catalog.service.MovieCatalogService;
import com.movierec.platform.recommendation.RecommendationService;
import com.movierec.platform.recommendation.dto.RecommendationResponse;
import com.movierec.platform.security.CustomUserPrincipal;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/movies")
@RequiredArgsConstructor
@Validated
public class MovieController {

    private final MovieCatalogService catalogService;
    private final RecommendationService recommendationService;

    @GetMapping("/search")
    public ResponseEntity<PagedResponse<MovieSummaryDto>> search(
            @RequestParam("query")
            @NotBlank(message = "Поисковый запрос не должен быть пустым")
            @Size(max = 200, message = "Поисковый запрос не должен превышать 200 символов")
            String query,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Номер страницы не может быть отрицательным")
            int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Размер страницы должен быть не меньше 1")
            @Max(value = 50, message = "Размер страницы не должен превышать 50")
            int size) {
        return DegradedModeHeaders.ok(catalogService.search(query, page, size));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<RecommendationResponse> recommendations(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Лимит должен быть не меньше 1")
            @Max(value = 50, message = "Лимит не должен превышать 50")
            int limit) {
        return ResponseEntity.ok(recommendationService.recommend(principal.getId(), limit));
    }

    @GetMapping("/top")
    public ResponseEntity<List<MovieSummaryDto>> top(
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Лимит должен быть не меньше 1")
            @Max(value = 250, message = "Лимит не должен превышать 250")
            int limit) {
        return ResponseEntity.ok(catalogService.getTopMovies(limit));
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<MovieDetailsDto> movie(
            @PathVariable @Positive(message = "Идентификатор фильма должен быть положительным") long id) {
        return ResponseEntity.ok(catalogService.getMovie(id));
    }

    @GetMapping("/{id:\\d+}/credits")
    public ResponseEntity<MovieCreditsDto> credits(
            @PathVariable @Positive(message = "Идентификатор фильма должен быть положительным") long id) {
        return ResponseEntity.ok(catalogService.getCredits(id));
    }

    @GetMapping("/{id:\\d+}/images")
    public ResponseEntity<MovieImagesDto> images(
            @PathVariable @Positive(message = "Идентификатор фильма должен быть положительным") long id) {
        return ResponseEntity.ok(catalogService.getImages(id));
    }
}
