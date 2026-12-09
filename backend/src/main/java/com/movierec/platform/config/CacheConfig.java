package com.movierec.platform.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * L1 in-memory cache: Caffeine, one-hour TTL and a hard cap of 2000 entries per
 * cache. L2 remains PostgreSQL ({@code cached_movies} / {@code movie_credits}).
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String GENRES = "genres";
    public static final String TOP_MOVIES = "topMovies";
    public static final String PERSONS = "persons";
    public static final String PERSON_MOVIES = "personMovies";
    public static final String COLLECTIONS = "collections";
    public static final String MOVIE_IMAGES = "movieImages";
    public static final String SEARCH_RESULTS = "searchResults";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager(
                GENRES, TOP_MOVIES, PERSONS, PERSON_MOVIES, COLLECTIONS, MOVIE_IMAGES, SEARCH_RESULTS);
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(2000)
                .expireAfterWrite(Duration.ofHours(1))
                .recordStats());
        return cacheManager;
    }
}
