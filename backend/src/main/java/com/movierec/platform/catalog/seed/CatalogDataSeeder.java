package com.movierec.platform.catalog.seed;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.catalog.dto.CastMemberPreviewDto;
import com.movierec.platform.catalog.dto.FullCastMemberDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.catalog.repository.MovieCreditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Hydrates the local PostgreSQL catalog with iconic Russian-language movies on
 * first start. The seed guarantees all catalog endpoints work offline, without
 * TMDB or Kinopoisk keys.
 */
@Component
@Order(10)
@RequiredArgsConstructor
@Slf4j
public class CatalogDataSeeder implements ApplicationRunner {

    static final String CATALOG_RESOURCE = "seed/catalog-ru.json";
    static final String PERSONS_RESOURCE = "seed/persons-ru.json";
    private static final int TOP_CAST_PREVIEW_SIZE = 5;

    private final ObjectMapper objectMapper;
    private final CatalogSeedProperties properties;
    private final CachedMovieRepository movieRepository;
    private final MovieCreditRepository creditRepository;
    private final LocalPersonRegistry personRegistry;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<PersonSeed> persons = readPersons();
        personRegistry.replaceSeedProfiles(persons);

        if (properties.seedEnabled() && movieRepository.count() == 0) {
            seedCatalog();
        }

        personRegistry.indexCatalogMovies(movieRepository.findAll(), creditRepository.findAll());
        log.info("Local catalog ready: {} movies, {} person profiles",
                movieRepository.count(), persons.size());
    }

    private void seedCatalog() {
        CatalogSeed seed = readCatalog();
        List<CachedMovie> movies = seed.movies().stream()
                .map(this::toMovie)
                .toList();
        movieRepository.saveAllAndFlush(movies);

        List<MovieCredit> credits = seed.movies().stream()
                .map(this::toCredit)
                .filter(Objects::nonNull)
                .toList();
        creditRepository.saveAllAndFlush(credits);

        log.info("Seeded {} Russian movies and {} credits", movies.size(), credits.size());
    }

    private CachedMovie toMovie(SeedMovie seed) {
        String director = seed.crew().directors().isEmpty()
                ? null
                : seed.crew().directors().stream()
                .map(directorDto -> directorDto.name())
                .filter(Objects::nonNull)
                .reduce((first, second) -> first + ", " + second)
                .orElse(null);

        List<CastMemberPreviewDto> topCast = seed.cast().stream()
                .limit(TOP_CAST_PREVIEW_SIZE)
                .map(member -> new CastMemberPreviewDto(
                        member.id(), member.name(), member.character(), member.photo()))
                .toList();

        return CachedMovie.builder()
                .id(seed.id())
                .title(seed.title())
                .originalTitle(seed.originalTitle())
                .overview(seed.overview())
                .releaseYear(seed.releaseYear())
                .rating(seed.rating())
                .ageRating(seed.ageRating())
                .posterPath(seed.posterPath())
                .director(director)
                .collectionId(seed.collectionId())
                .collectionName(seed.collectionName())
                .topCast(topCast)
                .backdrops(seed.backdrops())
                .trailerYoutubeId(seed.trailerYoutubeId())
                .genres(seed.genres())
                .cachedAt(Instant.now())
                .build();
    }

    private MovieCredit toCredit(SeedMovie seed) {
        if (seed.cast().isEmpty() && seed.crew() == null) {
            return null;
        }
        List<FullCastMemberDto> cast = seed.cast();
        return MovieCredit.builder()
                .movieId(seed.id())
                .castData(cast)
                .crewData(seed.crew())
                .updatedAt(Instant.now())
                .build();
    }

    private CatalogSeed readCatalog() {
        try (InputStream input = new ClassPathResource(CATALOG_RESOURCE).getInputStream()) {
            return objectMapper.readValue(input, CatalogSeed.class);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load catalog seed from " + CATALOG_RESOURCE, ex);
        }
    }

    private List<PersonSeed> readPersons() {
        try (InputStream input = new ClassPathResource(PERSONS_RESOURCE).getInputStream()) {
            return objectMapper.readValue(input, new TypeReference<>() {
            });
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load person seed from " + PERSONS_RESOURCE, ex);
        }
    }
}
