package com.movierec.platform.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.config.CacheConfig;
import com.movierec.platform.support.AbstractPostgresIntegrationTest;
import com.movierec.platform.user.UserRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Catalog, collection and person API integration tests")
class CatalogIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CachedMovieRepository movieRepository;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @Autowired
    private RateLimiterRegistry rateLimiterRegistry;

    @Autowired
    private RetryRegistry retryRegistry;

    @AfterEach
    void cleanUsers() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Cold-start seed fills the Russian catalog and at least three franchises")
    void seededCatalogContainsMoviesAndFranchises() {
        assertThat(movieRepository.count()).isGreaterThanOrEqualTo(30);

        List<Long> collections = jdbcTemplate.queryForList(
                "SELECT DISTINCT collection_id FROM cached_movies WHERE collection_id IS NOT NULL",
                Long.class);
        assertThat(collections).contains(119L, 263L, 230L, 2344L, 726871L, 87096L);
    }

    @Test
    @DisplayName("GET /movies/search returns Russian FTS results with degraded headers")
    void searchUsesRussianFtsAndDegradedHeaders() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/movies/search")
                        .param("query", "Интерстеллар")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Degraded-Mode", "true"))
                .andExpect(header().exists("X-Degraded-Message"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("content").isArray()).isTrue();
        assertThat(body.get("content").size()).isGreaterThan(0);
        assertThat(body.get("content").get(0).get("id").asLong()).isEqualTo(157336L);
        assertThat(body.get("content").get(0).get("posterUrl").asText())
                .startsWith("https://image.tmdb.org/t/p/w500/");

        String encodedMessage = result.getResponse().getHeader("X-Degraded-Message");
        assertThat(URLDecoder.decode(encodedMessage, StandardCharsets.UTF_8))
                .contains("локального каталога");
    }

    @Test
    @DisplayName("Russian FTS resolves morphology in title and director fields")
    void searchSupportsRussianMorphology() throws Exception {
        mockMvc.perform(get("/api/v1/movies/search").param("query", "матрица"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", org.hamcrest.Matchers.hasItem(603)));

        mockMvc.perform(get("/api/v1/movies/search").param("query", "Нолан"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", org.hamcrest.Matchers.hasItem(157336)));
    }

    @Test
    @DisplayName("GET /movies/search rejects a blank query")
    void blankSearchQueryIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/movies/search").param("query", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("GET /movies/top returns rating-ordered movies and populates L1")
    void topMoviesAreSortedAndCached() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/movies/top").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andReturn();

        JsonNode movies = objectMapper.readTree(result.getResponse().getContentAsString());
        for (int i = 1; i < movies.size(); i++) {
            assertThat(movies.get(i - 1).get("rating").decimalValue())
                    .isGreaterThanOrEqualTo(movies.get(i).get("rating").decimalValue());
        }

        Cache cache = cacheManager.getCache(CacheConfig.TOP_MOVIES);
        assertThat(cache).isNotNull();
        assertThat(cache.get("limit:5")).isNotNull();
    }

    @Test
    @DisplayName("GET /movies/{id} matches the required JSON contract")
    void movieDetailsMatchContract() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/movies/157336"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(157336))
                .andExpect(jsonPath("$.title").value("Интерстеллар"))
                .andExpect(jsonPath("$.originalTitle").value("Interstellar"))
                .andExpect(jsonPath("$.releaseYear").value(2014))
                .andExpect(jsonPath("$.ageRating").value("12+"))
                .andExpect(jsonPath("$.trailerYoutubeId").value("zSWdZVtXT7E"))
                .andExpect(jsonPath("$.director").value("Кристофер Нолан"))
                .andExpect(jsonPath("$.genres", org.hamcrest.Matchers.hasItem("фантастика")))
                .andExpect(jsonPath("$.topCast[0].id").value(10297))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("posterUrl").asText())
                .isEqualTo("https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg");
        assertThat(body.get("collectionId").isNull()).isTrue();
        assertThat(body.get("collectionName").isNull()).isTrue();
        assertThat(body.get("overview").asText()).contains("червоточину");
    }

    @Test
    @DisplayName("GET /movies/{id}/credits returns cast and categorized crew")
    void movieCreditsMatchContract() throws Exception {
        mockMvc.perform(get("/api/v1/movies/157336/credits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movieId").value(157336))
                .andExpect(jsonPath("$.cast[0].id").value(10297))
                .andExpect(jsonPath("$.cast[0].order").value(0))
                .andExpect(jsonPath("$.crew.directors[0].id").value(525))
                .andExpect(jsonPath("$.crew.composers[0].id").value(947))
                .andExpect(jsonPath("$.crew.camera[0].id").value(5580));
    }

    @Test
    @DisplayName("GET /movies/{id}/images returns preview and original CDN URLs")
    void movieImagesExposeBothCdnSizes() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/movies/157336/images"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movieId").value(157336))
                .andExpect(jsonPath("$.backdrops.length()", greaterThanOrEqualTo(2)))
                .andReturn();

        JsonNode images = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode first = images.get("backdrops").get(0);
        assertThat(first.get("previewUrl").asText()).startsWith("https://image.tmdb.org/t/p/w780/");
        assertThat(first.get("fullUrl").asText()).startsWith("https://image.tmdb.org/t/p/original/");
    }

    @Test
    @DisplayName("GET /collections/{id} returns a franchise ordered by release year")
    void collectionReturnsMoviesOrderedByReleaseYear() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/collections/119"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(119))
                .andExpect(jsonPath("$.name").value("Властелин колец"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("movies").size()).isEqualTo(3);
        assertThat(body.get("movies").get(0).get("releaseYear").asInt()).isEqualTo(2001);
        assertThat(body.get("movies").get(1).get("releaseYear").asInt()).isEqualTo(2002);
        assertThat(body.get("movies").get(2).get("releaseYear").asInt()).isEqualTo(2003);
    }

    @Test
    @DisplayName("GET /persons/{id} works offline from the local registry")
    void personDetailsUseLocalFallback() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/persons/525"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Degraded-Mode", "true"))
                .andExpect(jsonPath("$.id").value(525))
                .andExpect(jsonPath("$.name").value("Кристофер Нолан"))
                .andExpect(jsonPath("$.birthday").value("1970-07-30"))
                .andExpect(jsonPath("$.knownForDepartment").value("Directing"))
                .andExpect(jsonPath("$.topMovies.length()", greaterThanOrEqualTo(1)))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("photoUrl").asText()).startsWith("https://image.tmdb.org/t/p/w300/");
        assertThat(body.get("biography").asText()).contains("кинорежиссёр");
    }

    @Test
    @DisplayName("GET /persons/{id}/movies returns the full local filmography")
    void personMoviesReturnFullFilmography() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/persons/525/movies"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Degraded-Mode", "true"))
                .andReturn();

        JsonNode movies = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode interstellar = null;
        for (JsonNode movie : movies) {
            if (movie.get("id").asLong() == 157336L) {
                interstellar = movie;
            }
        }
        assertThat(interstellar).isNotNull();
        assertThat(interstellar.get("role").asText()).isEqualTo("Director");
        assertThat(interstellar.get("posterUrl").asText())
                .startsWith("https://image.tmdb.org/t/p/w500/");
        assertThat(interstellar.has("userStatus")).isFalse();
    }

    @Test
    @DisplayName("An authenticated user receives per-movie statuses in the filmography")
    void authenticatedPersonMoviesIncludeUserStatus() throws Exception {
        String email = "catalog-" + UUID.randomUUID() + "@example.com";
        MvcResult registration = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"password123","nickname":"Каталог"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode auth = objectMapper.readTree(registration.getResponse().getContentAsString());
        UUID userId = UUID.fromString(auth.get("user").get("id").asText());
        jdbcTemplate.update("""
                INSERT INTO user_movie_interactions (user_id, movie_id, status, rating)
                VALUES (?, 157336, 'WATCHED', 10)
                """, userId);

        mockMvc.perform(get("/api/v1/persons/525/movies")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + auth.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 157336)].userStatus",
                        org.hamcrest.Matchers.hasItem("WATCHED")));
    }

    @Test
    @DisplayName("Unknown catalog resources return 404 with specific error codes")
    void unknownResourcesReturnNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/movies/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MOVIE_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/movies/999999/credits"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MOVIE_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/collections/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COLLECTION_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/persons/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PERSON_NOT_FOUND"));
    }

    @Test
    @DisplayName("Resilience4j instances match the required fault-tolerance settings")
    void resilienceConfigurationMatchesSpecification() {
        var circuitBreaker = circuitBreakerRegistry.circuitBreaker("tmdb").getCircuitBreakerConfig();
        assertThat(circuitBreaker.getSlidingWindowSize()).isEqualTo(20);
        assertThat(circuitBreaker.getFailureRateThreshold()).isEqualTo(50f);
        assertThat(circuitBreaker.getSlowCallDurationThreshold()).isEqualTo(Duration.ofMillis(2500));
        assertThat(circuitBreaker.getWaitIntervalFunctionInOpenState().apply(1))
                .isEqualTo(30_000L);
        assertThat(circuitBreaker.getPermittedNumberOfCallsInHalfOpenState()).isEqualTo(5);

        var rateLimiter = rateLimiterRegistry.rateLimiter("tmdb").getRateLimiterConfig();
        assertThat(rateLimiter.getLimitForPeriod()).isEqualTo(40);
        assertThat(rateLimiter.getLimitRefreshPeriod()).isEqualTo(Duration.ofSeconds(1));

        var retry = retryRegistry.retry("tmdb").getRetryConfig();
        assertThat(retry.getMaxAttempts()).isEqualTo(3);
        Long firstRetryWait = retry.<Object>getIntervalBiFunction()
                .apply(1, io.github.resilience4j.core.functions.Either.left(new RuntimeException()));
        assertThat(firstRetryWait).isEqualTo(200L);

        assertThat(circuitBreakerRegistry.circuitBreaker("kinopoisk")).isNotNull();
        assertThat(rateLimiterRegistry.rateLimiter("kinopoisk")).isNotNull();
    }
}
