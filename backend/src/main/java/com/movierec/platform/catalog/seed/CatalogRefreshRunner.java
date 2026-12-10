package com.movierec.platform.catalog.seed;

import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.repository.MovieCreditRepository;
import com.movierec.platform.catalog.service.MovieCatalogService;
import com.movierec.platform.integration.tmdb.TmdbClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Optional one-shot refresh of the local top-rated cache from TMDB.
 *
 * <p>Enable with {@code CATALOG_REFRESH_ON_STARTUP=true}. This replaces stale
 * seed posters, ratings and credits in PostgreSQL and clears Caffeine L1 after
 * the batch. It is intentionally opt-in to avoid consuming TMDB quota on every
 * restart.</p>
 */
@Component
@Order(20)
@RequiredArgsConstructor
@Slf4j
public class CatalogRefreshRunner implements ApplicationRunner {

    private static final int REFRESH_LIMIT = 50;

    private final CatalogSeedProperties properties;
    private final CachedMovieRepository movieRepository;
    private final MovieCreditRepository creditRepository;
    private final TmdbClient tmdbClient;
    private final MovieCatalogService catalogService;
    private final LocalPersonRegistry personRegistry;

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.refreshOnStartup()) {
            return;
        }
        if (!tmdbClient.isConfigured()) {
            log.warn("Catalog refresh requested but TMDB_API_KEY is not configured");
            return;
        }

        List<CachedMovie> top = movieRepository.findAllByOrderByRatingDesc(
                PageRequest.of(0, REFRESH_LIMIT));
        int refreshed = 0;
        for (CachedMovie movie : top) {
            try {
                catalogService.refreshMovie(movie.getId());
                refreshed++;
            } catch (RuntimeException ex) {
                log.warn("Unable to refresh movie {} from TMDB: {}", movie.getId(), ex.getMessage());
            }
        }

        personRegistry.indexCatalogMovies(movieRepository.findAll(), creditRepository.findAll());
        log.info("Catalog refresh finished: {}/{} movies updated from TMDB and L1 cleared",
                refreshed, top.size());
    }
}
