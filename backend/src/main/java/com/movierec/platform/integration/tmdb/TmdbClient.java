package com.movierec.platform.integration.tmdb;

import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.dto.CrewDataDto;
import com.movierec.platform.catalog.dto.CrewMemberDto;
import com.movierec.platform.catalog.dto.DirectorDto;
import com.movierec.platform.catalog.dto.FullCastMemberDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;
import com.movierec.platform.integration.ExternalApiClientException;
import com.movierec.platform.integration.ExternalApiException;
import com.movierec.platform.integration.ExternalApiServerException;
import com.movierec.platform.integration.ExternalApiUnavailableException;
import com.movierec.platform.integration.model.ExternalCollection;
import com.movierec.platform.integration.model.ExternalFilmographyItem;
import com.movierec.platform.integration.model.ExternalMovieBundle;
import com.movierec.platform.integration.model.ExternalPerson;
import com.movierec.platform.integration.tmdb.dto.TmdbDtos;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * TMDB API v3 client (primary provider). Every HTTP method is protected by a
 * Resilience4j circuit breaker, rate limiter and bounded exponential retry.
 */
@Component
@Slf4j
public class TmdbClient {

    private static final int MAX_TOP_CAST = 10;
    private static final int MAX_BACKDROPS = 12;

    private final TmdbProperties properties;
    private final RestClient restClient;

    public TmdbClient(TmdbProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeoutMs());
        requestFactory.setReadTimeout(properties.readTimeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @CircuitBreaker(name = "tmdb")
    @RateLimiter(name = "tmdb")
    @Retry(name = "tmdb")
    public List<CachedMovie> searchMovies(String query, int page) {
        requireConfigured();
        try {
            TmdbDtos.SearchResponse response = get("/search/movie", TmdbDtos.SearchResponse.class, Map.of(
                    "query", query,
                    "page", page,
                    "include_adult", false));
            if (response == null || response.results() == null) {
                return List.of();
            }
            return response.results().stream().map(this::toPartialMovie).toList();
        } catch (RestClientResponseException ex) {
            throw mapException(ex, "TMDB search failed");
        }
    }

    @CircuitBreaker(name = "tmdb")
    @RateLimiter(name = "tmdb")
    @Retry(name = "tmdb")
    public Optional<ExternalMovieBundle> fetchMovie(long id) {
        requireConfigured();
        try {
            TmdbDtos.Movie movie = get("/movie/" + id, TmdbDtos.Movie.class, Map.of(
                    "append_to_response", "credits,images,videos,release_dates"));
            return movie == null ? Optional.empty() : Optional.of(toBundle(movie));
        } catch (RestClientResponseException ex) {
            if (isNotFound(ex)) {
                return Optional.empty();
            }
            throw mapException(ex, "TMDB movie fetch failed");
        }
    }

    @CircuitBreaker(name = "tmdb")
    @RateLimiter(name = "tmdb")
    @Retry(name = "tmdb")
    public Optional<ExternalCollection> fetchCollection(long id) {
        requireConfigured();
        try {
            TmdbDtos.CollectionResponse collection =
                    get("/collection/" + id, TmdbDtos.CollectionResponse.class, Map.of());
            if (collection == null) {
                return Optional.empty();
            }
            List<CachedMovie> movies = collection.parts() == null
                    ? List.of()
                    : collection.parts().stream().map(this::toPartialMovie).toList();
            return Optional.of(new ExternalCollection(collection.id(), collection.name(), movies));
        } catch (RestClientResponseException ex) {
            if (isNotFound(ex)) {
                return Optional.empty();
            }
            throw mapException(ex, "TMDB collection fetch failed");
        }
    }

    @CircuitBreaker(name = "tmdb")
    @RateLimiter(name = "tmdb")
    @Retry(name = "tmdb")
    public Optional<ExternalPerson> fetchPerson(long id) {
        requireConfigured();
        try {
            TmdbDtos.Person person =
                    get("/person/" + id, TmdbDtos.Person.class, Map.of(
                            "append_to_response", "combined_credits"));
            return person == null ? Optional.empty() : Optional.of(toPerson(person));
        } catch (RestClientResponseException ex) {
            if (isNotFound(ex)) {
                return Optional.empty();
            }
            throw mapException(ex, "TMDB person fetch failed");
        }
    }

    @CircuitBreaker(name = "tmdb")
    @RateLimiter(name = "tmdb")
    @Retry(name = "tmdb")
    public Optional<List<String>> fetchBackdrops(long id) {
        requireConfigured();
        try {
            TmdbDtos.Images images = get("/movie/" + id + "/images", TmdbDtos.Images.class,
                    Map.of("include_image_language", "ru,en,null"));
            if (images == null) {
                return Optional.of(List.of());
            }
            return Optional.of(backdropPaths(images));
        } catch (RestClientResponseException ex) {
            if (isNotFound(ex)) {
                return Optional.empty();
            }
            throw mapException(ex, "TMDB images fetch failed");
        }
    }

    private <T> T get(String path, Class<T> type, Map<String, ?> params) {
        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path(path)
                            .queryParam("api_key", properties.apiKey())
                            .queryParam("language", properties.language());
                    params.forEach(uriBuilder::queryParam);
                    return uriBuilder.build();
                })
                .retrieve()
                .body(type);
    }

    private void requireConfigured() {
        if (!properties.isConfigured()) {
            throw new ExternalApiUnavailableException("TMDB API key is not configured");
        }
    }

    private CachedMovie toPartialMovie(TmdbDtos.Movie movie) {
        TmdbDtos.CollectionRef collection = movie.belongsToCollection();
        return CachedMovie.builder()
                .id(movie.id())
                .title(firstNonBlank(movie.title(), movie.originalTitle(), "Без названия"))
                .originalTitle(movie.originalTitle())
                .overview(movie.overview())
                .releaseYear(parseYear(movie.releaseDate()))
                .rating(movie.voteAverage())
                .ageRating(ageRating(movie.releaseDates()))
                .posterPath(movie.posterPath())
                .director(director(movie.credits()))
                .collectionId(collection == null ? null : collection.id())
                .collectionName(collection == null ? null : collection.name())
                .topCast(topCast(movie.credits()))
                .backdrops(backdropPaths(movie.images(), movie.backdropPath()))
                .trailerYoutubeId(trailerId(movie.videos()))
                .genres(genreNames(movie.genres()))
                .cachedAt(Instant.now())
                .build();
    }

    private ExternalMovieBundle toBundle(TmdbDtos.Movie movie) {
        CachedMovie cachedMovie = toPartialMovie(movie);
        MovieCredit credit = MovieCredit.builder()
                .movieId(movie.id())
                .castData(fullCast(movie.credits()))
                .crewData(crew(movie.credits()))
                .updatedAt(Instant.now())
                .build();
        return new ExternalMovieBundle(cachedMovie, credit);
    }

    private List<CastMemberPreviewDto> topCast(TmdbDtos.Credits credits) {
        if (credits == null || credits.cast() == null) {
            return List.of();
        }
        return credits.cast().stream()
                .sorted(Comparator.comparing(TmdbDtos.CastMember::order,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(MAX_TOP_CAST)
                .map(member -> new CastMemberPreviewDto(
                        member.id(), member.name(), member.character(), member.profilePath()))
                .toList();
    }

    private List<FullCastMemberDto> fullCast(TmdbDtos.Credits credits) {
        if (credits == null || credits.cast() == null) {
            return List.of();
        }
        return credits.cast().stream()
                .sorted(Comparator.comparing(TmdbDtos.CastMember::order,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(member -> new FullCastMemberDto(
                        member.id(), member.name(), member.character(), member.profilePath(), member.order()))
                .toList();
    }

    private CrewDataDto crew(TmdbDtos.Credits credits) {
        if (credits == null || credits.crew() == null) {
            return CrewDataDto.empty();
        }

        List<DirectorDto> directors = credits.crew().stream()
                .filter(member -> "Director".equalsIgnoreCase(member.job()))
                .map(member -> new DirectorDto(member.id(), member.name(), member.profilePath()))
                .distinct()
                .toList();

        List<CrewMemberDto> writers = credits.crew().stream()
                .filter(member -> "Writing".equalsIgnoreCase(member.department())
                        || containsAny(member.job(), "Writer", "Screenplay", "Story"))
                .map(member -> new CrewMemberDto(member.id(), member.name(), member.job()))
                .distinct()
                .toList();

        List<CrewMemberDto> producers = credits.crew().stream()
                .filter(member -> containsAny(member.job(), "Producer"))
                .map(member -> new CrewMemberDto(member.id(), member.name(), member.job()))
                .distinct()
                .toList();

        List<CrewMemberDto> composers = credits.crew().stream()
                .filter(member -> "Original Music Composer".equalsIgnoreCase(member.job())
                        || "Composer".equalsIgnoreCase(member.job())
                        || "Music".equalsIgnoreCase(member.department()))
                .map(member -> new CrewMemberDto(member.id(), member.name(), member.job()))
                .distinct()
                .toList();

        List<CrewMemberDto> camera = credits.crew().stream()
                .filter(member -> "Director of Photography".equalsIgnoreCase(member.job())
                        || "Cinematography".equalsIgnoreCase(member.department()))
                .map(member -> new CrewMemberDto(member.id(), member.name(), member.job()))
                .distinct()
                .toList();

        return new CrewDataDto(directors, writers, producers, composers, camera);
    }

    private String director(TmdbDtos.Credits credits) {
        if (credits == null || credits.crew() == null) {
            return null;
        }
        return credits.crew().stream()
                .filter(member -> "Director".equalsIgnoreCase(member.job()))
                .map(TmdbDtos.CrewMember::name)
                .filter(name -> name != null && !name.isBlank())
                .distinct()
                .reduce((first, second) -> first + ", " + second)
                .orElse(null);
    }

    private List<String> genreNames(List<TmdbDtos.Genre> genres) {
        if (genres == null) {
            return List.of();
        }
        return genres.stream()
                .map(TmdbDtos.Genre::name)
                .filter(name -> name != null && !name.isBlank())
                .map(name -> name.toLowerCase(Locale.forLanguageTag("ru")))
                .distinct()
                .toList();
    }

    private List<String> backdropPaths(TmdbDtos.Images images, String fallbackPath) {
        List<String> paths = images == null ? List.of() : backdropPaths(images);
        if (!paths.isEmpty()) {
            return paths;
        }
        return fallbackPath == null || fallbackPath.isBlank() ? List.of() : List.of(fallbackPath);
    }

    private List<String> backdropPaths(TmdbDtos.Images images) {
        if (images == null || images.backdrops() == null) {
            return List.of();
        }
        return images.backdrops().stream()
                .filter(image -> image.filePath() != null && !image.filePath().isBlank())
                .filter(image -> image.aspectRatio() == null || image.aspectRatio() > 1.5)
                .limit(MAX_BACKDROPS)
                .map(TmdbDtos.Image::filePath)
                .toList();
    }

    private String trailerId(TmdbDtos.Videos videos) {
        if (videos == null || videos.results() == null) {
            return null;
        }
        return videos.results().stream()
                .filter(video -> "YouTube".equalsIgnoreCase(video.site()))
                .filter(video -> "Trailer".equalsIgnoreCase(video.type()) || "Teaser".equalsIgnoreCase(video.type()))
                .filter(video -> video.key() != null && video.key().length() == 11)
                .sorted(Comparator
                        .comparing((TmdbDtos.Video video) -> Boolean.TRUE.equals(video.official())).reversed()
                        .thenComparing(video -> languageRank(video.language())))
                .map(TmdbDtos.Video::key)
                .findFirst()
                .orElse(null);
    }

    private String ageRating(TmdbDtos.ReleaseDates releaseDates) {
        if (releaseDates == null || releaseDates.results() == null) {
            return null;
        }
        return certificationFor(releaseDates, "RU")
                .or(() -> certificationFor(releaseDates, "US"))
                .orElseGet(() -> releaseDates.results().stream()
                        .map(this::preferredCertification)
                        .filter(certification -> certification != null)
                        .findFirst()
                        .orElse(null));
    }

    private Optional<String> certificationFor(TmdbDtos.ReleaseDates releaseDates, String country) {
        return releaseDates.results().stream()
                .filter(entry -> country.equalsIgnoreCase(entry.countryCode()))
                .map(this::preferredCertification)
                .filter(certification -> certification != null)
                .findFirst();
    }

    private String preferredCertification(TmdbDtos.CountryReleaseDates entry) {
        if (entry == null || entry.releaseDates() == null) {
            return null;
        }
        return entry.releaseDates().stream()
                .filter(date -> date.certification() != null && !date.certification().isBlank())
                .sorted(Comparator.comparingInt(date -> certificationTypeRank(date.type())))
                .map(date -> date.certification().trim())
                .findFirst()
                .orElse(null);
    }

    private int certificationTypeRank(Integer type) {
        if (type == null) {
            return 9;
        }
        return switch (type) {
            case 3 -> 0; // Theatrical
            case 2 -> 1; // Theatrical (limited)
            case 4 -> 2; // Digital
            case 5 -> 3; // Physical
            case 1 -> 4; // Premiere
            case 6 -> 5; // TV
            default -> 9;
        };
    }

    private int languageRank(String language) {
        if ("ru".equalsIgnoreCase(language)) {
            return 0;
        }
        if ("en".equalsIgnoreCase(language)) {
            return 1;
        }
        return 2;
    }

    private ExternalPerson toPerson(TmdbDtos.Person person) {
        Map<Long, ExternalFilmographyItem> items = new LinkedHashMap<>();
        TmdbDtos.CombinedCredits credits = person.combinedCredits();

        if (credits != null && credits.crew() != null) {
            credits.crew().stream()
                    .filter(member -> member.id() != null)
                    .sorted(Comparator.comparing(TmdbDtos.CombinedCrew::releaseDate,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .forEach(member -> items.putIfAbsent(member.id(), new ExternalFilmographyItem(
                            member.id(),
                            firstNonBlank(member.title(), member.originalTitle(), "Без названия"),
                            member.originalTitle(),
                            parseYear(member.releaseDate()),
                            member.voteAverage(),
                            member.posterPath(),
                            roleForJob(member.job()))));
        }

        if (credits != null && credits.cast() != null) {
            credits.cast().stream()
                    .filter(member -> member.id() != null)
                    .sorted(Comparator.comparing(TmdbDtos.CombinedCast::releaseDate,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .forEach(member -> items.putIfAbsent(member.id(), new ExternalFilmographyItem(
                            member.id(),
                            firstNonBlank(member.title(), member.originalTitle(), "Без названия"),
                            member.originalTitle(),
                            parseYear(member.releaseDate()),
                            member.voteAverage(),
                            member.posterPath(),
                            "Actor")));
        }

        List<ExternalFilmographyItem> filmography = new ArrayList<>(items.values());
        filmography.sort(Comparator
                .comparing(ExternalFilmographyItem::releaseYear,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ExternalFilmographyItem::rating,
                        Comparator.nullsLast(Comparator.reverseOrder())));

        return new ExternalPerson(
                person.id(),
                person.name(),
                person.profilePath(),
                person.biography(),
                person.birthday(),
                person.knownForDepartment(),
                filmography);
    }

    private String roleForJob(String job) {
        if (job == null) {
            return "Crew";
        }
        if ("Director".equalsIgnoreCase(job)) {
            return "Director";
        }
        return job;
    }

    private Short parseYear(String date) {
        if (date == null || date.length() < 4) {
            return null;
        }
        try {
            return Short.parseShort(date.substring(0, 4));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean containsAny(String value, String... parts) {
        if (value == null) {
            return false;
        }
        for (String part : parts) {
            if (value.contains(part)) {
                return true;
            }
        }
        return false;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private boolean isNotFound(RestClientResponseException ex) {
        return ex.getStatusCode().value() == 404;
    }

    private ExternalApiException mapException(RestClientResponseException ex, String message) {
        if (ex.getStatusCode().is5xxServerError()) {
            return new ExternalApiServerException(message + ": " + ex.getStatusCode(), ex);
        }
        log.warn("{}: {} {}", message, ex.getStatusCode(), ex.getResponseBodyAsString());
        return new ExternalApiClientException(message + ": " + ex.getStatusCode(), ex);
    }
}
