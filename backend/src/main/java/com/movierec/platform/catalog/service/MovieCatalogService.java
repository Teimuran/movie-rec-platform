package com.movierec.platform.catalog.service;

import com.movierec.platform.catalog.dto.CollectionDto;
import com.movierec.platform.catalog.dto.MovieCreditsDto;
import com.movierec.platform.catalog.dto.MovieDetailsDto;
import com.movierec.platform.catalog.dto.MovieImagesDto;
import com.movierec.platform.catalog.dto.MovieSummaryDto;
import com.movierec.platform.catalog.dto.PagedResponse;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;
import com.movierec.platform.catalog.exception.CollectionNotFoundException;
import com.movierec.platform.catalog.exception.MovieNotFoundException;
import com.movierec.platform.catalog.mapper.CatalogMapper;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.repository.MovieCreditRepository;
import com.movierec.platform.config.CacheConfig;
import com.movierec.platform.integration.kinopoisk.KinopoiskClient;
import com.movierec.platform.integration.kinopoisk.dto.KinopoiskDtos;
import com.movierec.platform.integration.model.ExternalCollection;
import com.movierec.platform.integration.model.ExternalMovieBundle;
import com.movierec.platform.integration.tmdb.TmdbClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Catalog facade implementing cache-aside L2 (PostgreSQL) hydration, L1
 * (Caffeine) reads and graceful degradation to local Russian FTS.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MovieCatalogService {

    private final CachedMovieRepository movieRepository;
    private final MovieCreditRepository creditRepository;
    private final CatalogMapper mapper;
    private final CatalogL1Cache l1Cache;
    private final TmdbClient tmdbClient;
    private final KinopoiskClient kinopoiskClient;

    public ServiceResult<PagedResponse<MovieSummaryDto>> search(String query, int page, int size) {
        String normalized = query.trim();
        String cacheKey = normalized.toLowerCase(Locale.ROOT) + "|" + page + "|" + size;

        Optional<ServiceResult<PagedResponse<MovieSummaryDto>>> cached =
                l1Cache.get(CacheConfig.SEARCH_RESULTS, cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        Page<CachedMovie> localPage = movieRepository.searchByRussianFts(
                normalized, PageRequest.of(page, size));

        LinkedHashMap<Long, MovieSummaryDto> merged = new LinkedHashMap<>();
        localPage.getContent().forEach(movie -> merged.put(movie.getId(), mapper.toSummary(movie)));

        if (tmdbClient.isConfigured()) {
            try {
                List<CachedMovie> external = tmdbClient.searchMovies(normalized, page + 1);
                // External results are primary; local L2 fills gaps without duplicates.
                LinkedHashMap<Long, MovieSummaryDto> combined = new LinkedHashMap<>();
                external.forEach(movie -> combined.put(movie.getId(), mapper.toSummary(movie)));
                merged.forEach(combined::putIfAbsent);

                PagedResponse<MovieSummaryDto> response = pageResponse(combined, localPage, page, size);
                ServiceResult<PagedResponse<MovieSummaryDto>> result = ServiceResult.ok(response);
                l1Cache.put(CacheConfig.SEARCH_RESULTS, cacheKey, result);
                return result;
            } catch (RuntimeException ex) {
                log.warn("TMDB search unavailable, using local FTS: {}", ex.getMessage());
            }
        } else {
            log.debug("TMDB API key is not configured; using local FTS");
        }

        enrichWithKinopoisk(normalized, page, size, merged);

        PagedResponse<MovieSummaryDto> response = pageResponse(merged, localPage, page, size);
        ServiceResult<PagedResponse<MovieSummaryDto>> result = ServiceResult.degraded(response);
        l1Cache.put(CacheConfig.SEARCH_RESULTS, cacheKey, result);
        return result;
    }

    public List<MovieSummaryDto> getTopMovies(int limit) {
        String cacheKey = "limit:" + limit;
        Optional<List<MovieSummaryDto>> cached = l1Cache.get(CacheConfig.TOP_MOVIES, cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        List<MovieSummaryDto> movies = movieRepository
                .findAllByOrderByRatingDesc(PageRequest.of(0, limit))
                .stream()
                .map(mapper::toSummary)
                .toList();
        l1Cache.put(CacheConfig.TOP_MOVIES, cacheKey, movies);
        return movies;
    }

    public CollectionDto getCollection(long collectionId) {
        Optional<CollectionDto> cached = l1Cache.get(CacheConfig.COLLECTIONS, collectionId);
        if (cached.isPresent()) {
            return cached.get();
        }

        List<CachedMovie> local = movieRepository.findByCollectionIdOrderByReleaseYearAsc(collectionId);
        if (!local.isEmpty()) {
            CollectionDto collection = mapper.toCollection(collectionId, collectionName(local), local);
            l1Cache.put(CacheConfig.COLLECTIONS, collectionId, collection);
            return collection;
        }

        if (tmdbClient.isConfigured()) {
            try {
                Optional<ExternalCollection> external = tmdbClient.fetchCollection(collectionId);
                if (external.isPresent()) {
                    ExternalCollection value = external.get();
                    CollectionDto collection = mapper.toCollection(
                            value.id(), value.name() == null ? "Подборка" : value.name(), value.movies());
                    l1Cache.put(CacheConfig.COLLECTIONS, collectionId, collection);
                    return collection;
                }
            } catch (RuntimeException ex) {
                log.warn("TMDB collection fetch failed: {}", ex.getMessage());
            }
        }

        throw new CollectionNotFoundException(collectionId);
    }

    public MovieDetailsDto getMovie(long movieId) {
        Optional<CachedMovie> local = movieRepository.findById(movieId);
        if (local.isPresent()) {
            return mapper.toDetails(local.get());
        }

        Optional<ExternalMovieBundle> bundle = hydrateMovie(movieId);
        if (bundle.isPresent()) {
            return mapper.toDetails(bundle.get().movie());
        }

        throw new MovieNotFoundException(movieId);
    }

    /**
     * Force-refreshes a cached movie from TMDB. Used by the controlled startup
     * refresher to replace stale seed metadata and images.
     */
    public MovieDetailsDto refreshMovie(long movieId) {
        if (!tmdbClient.isConfigured()) {
            throw new IllegalStateException("TMDB API key is not configured");
        }
        Optional<ExternalMovieBundle> bundle = tmdbClient.fetchMovie(movieId);
        if (bundle.isEmpty()) {
            throw new MovieNotFoundException(movieId);
        }

        CachedMovie movie = movieRepository.save(bundle.get().movie());
        creditRepository.save(bundle.get().credit());
        l1Cache.clearAll();
        return mapper.toDetails(movie);
    }

    public MovieCreditsDto getCredits(long movieId) {
        Optional<MovieCredit> local = creditRepository.findById(movieId);
        if (local.isPresent()) {
            return mapper.toCredits(local.get());
        }

        Optional<ExternalMovieBundle> bundle = hydrateMovie(movieId);
        if (bundle.isPresent()) {
            return mapper.toCredits(bundle.get().credit());
        }

        throw new MovieNotFoundException(movieId);
    }

    public MovieImagesDto getImages(long movieId) {
        Optional<MovieImagesDto> cached = l1Cache.get(CacheConfig.MOVIE_IMAGES, movieId);
        if (cached.isPresent()) {
            return cached.get();
        }

        Optional<CachedMovie> local = movieRepository.findById(movieId);
        if (local.isEmpty()) {
            local = hydrateMovie(movieId).map(ExternalMovieBundle::movie);
        }
        if (local.isEmpty()) {
            throw new MovieNotFoundException(movieId);
        }

        CachedMovie movie = local.get();
        if ((movie.getBackdrops() == null || movie.getBackdrops().isEmpty()) && tmdbClient.isConfigured()) {
            try {
                Optional<List<String>> external = tmdbClient.fetchBackdrops(movieId);
                if (external.isPresent() && !external.get().isEmpty()) {
                    movie.setBackdrops(external.get());
                    movie = movieRepository.save(movie);
                }
            } catch (RuntimeException ex) {
                log.warn("TMDB images fetch failed for movie {}: {}", movieId, ex.getMessage());
            }
        }

        MovieImagesDto images = mapper.toImages(movie);
        l1Cache.put(CacheConfig.MOVIE_IMAGES, movieId, images);
        return images;
    }

    private Optional<ExternalMovieBundle> hydrateMovie(long movieId) {
        if (!tmdbClient.isConfigured()) {
            return Optional.empty();
        }
        try {
            Optional<ExternalMovieBundle> bundle = tmdbClient.fetchMovie(movieId);
            if (bundle.isPresent()) {
                CachedMovie movie = movieRepository.save(bundle.get().movie());
                creditRepository.save(bundle.get().credit());
                l1Cache.evict(CacheConfig.MOVIE_IMAGES, movieId);
                return Optional.of(new ExternalMovieBundle(movie, bundle.get().credit()));
            }
        } catch (RuntimeException ex) {
            log.warn("TMDB movie hydration failed for {}: {}", movieId, ex.getMessage());
        }
        return Optional.empty();
    }

    private void enrichWithKinopoisk(String query, int page, int size,
                                     LinkedHashMap<Long, MovieSummaryDto> merged) {
        if (!kinopoiskClient.isConfigured()) {
            return;
        }
        try {
            List<KinopoiskDtos.Film> films = kinopoiskClient.searchMovies(query, page + 1);
            for (KinopoiskDtos.Film film : films) {
                if (merged.size() >= size) {
                    break;
                }
                String title = film.nameRu() != null && !film.nameRu().isBlank()
                        ? film.nameRu()
                        : film.nameEn();
                if (title == null || title.isBlank()) {
                    continue;
                }
                Short year = parseYear(film.year());
                movieRepository.findFirstByTitleIgnoreCaseAndReleaseYear(title, year)
                        .ifPresent(movie -> merged.putIfAbsent(movie.getId(), mapper.toSummary(movie)));
            }
        } catch (RuntimeException ex) {
            log.warn("Kinopoisk fallback unavailable: {}", ex.getMessage());
        }
    }

    private PagedResponse<MovieSummaryDto> pageResponse(LinkedHashMap<Long, MovieSummaryDto> merged,
                                                        Page<CachedMovie> localPage,
                                                        int page, int size) {
        List<MovieSummaryDto> content = merged.values().stream().limit(size).toList();
        long total = Math.max(localPage.getTotalElements(), merged.size());
        return PagedResponse.of(content, page, size, total);
    }

    private String collectionName(List<CachedMovie> movies) {
        return movies.stream()
                .map(CachedMovie::getCollectionName)
                .filter(name -> name != null && !name.isBlank())
                .findFirst()
                .orElse("Подборка");
    }

    private Short parseYear(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String digits = value.length() >= 4 ? value.substring(0, 4) : value;
        try {
            return Short.parseShort(digits);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
