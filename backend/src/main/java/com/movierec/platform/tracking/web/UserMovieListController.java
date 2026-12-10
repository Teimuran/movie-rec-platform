package com.movierec.platform.tracking.web;

import com.movierec.platform.security.CustomUserPrincipal;
import com.movierec.platform.tracking.MovieListStatus;
import com.movierec.platform.tracking.dto.UserMovieListRequest;
import com.movierec.platform.tracking.dto.UserMovieListResponse;
import com.movierec.platform.tracking.service.UserMovieListService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/me/lists")
@RequiredArgsConstructor
@Validated
public class UserMovieListController {

    private final UserMovieListService movieListService;

    @GetMapping
    public ResponseEntity<List<UserMovieListResponse>> getLists(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(required = false) MovieListStatus status) {
        return ResponseEntity.ok(movieListService.getLists(principal.getId(), status));
    }

    @PostMapping
    public ResponseEntity<UserMovieListResponse> upsert(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody UserMovieListRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movieListService.upsert(principal.getId(), request));
    }

    @DeleteMapping("/{movieId:\\d+}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable @Positive(message = "Идентификатор фильма должен быть положительным") long movieId) {
        movieListService.delete(principal.getId(), movieId);
        return ResponseEntity.noContent().build();
    }
}
