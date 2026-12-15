package com.movierec.platform.catalog;

import com.movierec.platform.catalog.dto.PagedResponse;
import com.movierec.platform.catalog.dto.MovieSummaryDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;
import com.movierec.platform.catalog.mapper.CatalogMapper;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.repository.MovieCreditRepository;
import com.movierec.platform.catalog.service.CatalogL1Cache;
import com.movierec.platform.catalog.service.MovieCatalogService;
import com.movierec.platform.catalog.service.ServiceResult;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import com.movierec.platform.config.CacheConfig;
import com.movierec.platform.integration.ExternalApiUnavailableException;
import com.movierec.platform.integration.kinopoisk.KinopoiskClient;
import com.movierec.platform.integration.model.ExternalMovieBundle;
import com.movierec.platform.integration.tmdb.TmdbClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovieCatalogServiceTest {

    @Mock
    private CachedMovieRepository movieRepository;

    @Mock
    private MovieCreditRepository creditRepository;

    @Mock
    private CatalogL1Cache l1Cache;

    @Mock
    private TmdbClient tmdbClient;

    @Mock
    private KinopoiskClient kinopoiskClient;

    private MovieCatalogService service;

    @BeforeEach
    void setUp() {
        CatalogMapper mapper = new CatalogMapper(new TmdbMediaUrlBuilder("https://image.tmdb.org/t/p/"));
        service = new MovieCatalogService(
                movieRepository, creditRepository, mapper, l1Cache, tmdbClient, kinopoiskClient);
    }

    @Test
    void searchFallsBackToLocalFtsWhenTmdbFails() {
        CachedMovie matrix = movie(603L, "Матрица", new BigDecimal("8.2"));
        doReturn(Optional.empty()).when(l1Cache).get(CacheConfig.SEARCH_RESULTS, "матрица|0|10");
        when(movieRepository.searchByRussianFts("матрица", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(matrix), PageRequest.of(0, 10), 1));
        when(tmdbClient.isConfigured()).thenReturn(true);
        when(tmdbClient.searchMovies("матрица", 1))
                .thenThrow(new ExternalApiUnavailableException("Circuit breaker is OPEN"));
        when(kinopoiskClient.isConfigured()).thenReturn(false);

        ServiceResult<PagedResponse<MovieSummaryDto>> result = service.search("матрица", 0, 10);

        assertThat(result.degraded()).isTrue();
        assertThat(result.message()).contains("локального каталога");
        assertThat(result.data().content()).hasSize(1);
        assertThat(result.data().content().get(0).id()).isEqualTo(603L);
        verify(l1Cache).put(CacheConfig.SEARCH_RESULTS, "матрица|0|10", result);
    }

    @Test
    void searchReturnsExternalResultsWithoutDegradedFlag() {
        CachedMovie external = movie(999L, "Внешний фильм", new BigDecimal("7.7"));
        doReturn(Optional.empty()).when(l1Cache).get(CacheConfig.SEARCH_RESULTS, "фильм|0|10");
        when(movieRepository.searchByRussianFts("фильм", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));
        when(tmdbClient.isConfigured()).thenReturn(true);
        when(tmdbClient.searchMovies("фильм", 1)).thenReturn(List.of(external));

        ServiceResult<PagedResponse<MovieSummaryDto>> result = service.search("фильм", 0, 10);

        assertThat(result.degraded()).isFalse();
        assertThat(result.message()).isNull();
        assertThat(result.data().content()).extracting(MovieSummaryDto::id).containsExactly(999L);
    }

    @Test
    void topMoviesUseL1CacheOnHit() {
        MovieSummaryDto cached = new MovieSummaryDto(603L, "Матрица", "The Matrix", (short) 1999,
                new BigDecimal("8.2"), "https://image.tmdb.org/t/p/w500/p.jpg", "Лана Вачовски");
        doReturn(Optional.of(List.of(cached))).when(l1Cache).get(CacheConfig.TOP_MOVIES, "limit:5");

        List<MovieSummaryDto> top = service.getTopMovies(5);

        assertThat(top).containsExactly(cached);
        verifyNoInteractions(movieRepository);
    }

    @Test
    void movieIsHydratedFromTmdbOnL2Miss() {
        CachedMovie movie = movie(157336L, "Интерстеллар", new BigDecimal("8.6"));
        MovieCredit credit = MovieCredit.builder().movieId(157336L).build();
        when(movieRepository.findById(157336L)).thenReturn(Optional.empty());
        when(tmdbClient.isConfigured()).thenReturn(true);
        when(tmdbClient.fetchMovie(157336L)).thenReturn(Optional.of(new ExternalMovieBundle(movie, credit)));
        when(movieRepository.save(any(CachedMovie.class))).thenReturn(movie);
        when(creditRepository.save(any(MovieCredit.class))).thenReturn(credit);

        var details = service.getMovie(157336L);

        assertThat(details.id()).isEqualTo(157336L);
        assertThat(details.title()).isEqualTo("Интерстеллар");
        assertThat(details.ageRating()).isEqualTo("16+");
        verify(movieRepository).save(any(CachedMovie.class));
        verify(creditRepository).save(any(MovieCredit.class));
    }

    @Test
    void missingMovieWithNoExternalKeyThrowsNotFound() {
        when(movieRepository.findById(404L)).thenReturn(Optional.empty());
        when(tmdbClient.isConfigured()).thenReturn(false);

        assertThatThrownBy(() -> service.getMovie(404L))
                .isInstanceOf(com.movierec.platform.catalog.exception.MovieNotFoundException.class);
    }

    private CachedMovie movie(Long id, String title, BigDecimal rating) {
        return CachedMovie.builder()
                .id(id)
                .title(title)
                .originalTitle("Original")
                .releaseYear((short) 2010)
                .rating(rating)
                .ageRating("16+")
                .posterPath("/poster.jpg")
                .build();
    }
}
