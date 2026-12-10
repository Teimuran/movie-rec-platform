package com.movierec.platform.catalog.service;

import com.movierec.platform.catalog.dto.PersonDetailsDto;
import com.movierec.platform.catalog.dto.PersonMovieDto;
import com.movierec.platform.catalog.dto.PersonTopMovieDto;
import com.movierec.platform.catalog.exception.PersonNotFoundException;
import com.movierec.platform.catalog.mapper.CatalogMapper;
import com.movierec.platform.catalog.repository.MovieCreditRepository;
import com.movierec.platform.catalog.repository.PersonFilmographyProjection;
import com.movierec.platform.catalog.seed.LocalPersonRegistry;
import com.movierec.platform.common.media.TmdbMediaUrlBuilder;
import com.movierec.platform.config.CacheConfig;
import com.movierec.platform.integration.model.ExternalFilmographyItem;
import com.movierec.platform.integration.model.ExternalPerson;
import com.movierec.platform.integration.tmdb.TmdbClient;
import com.movierec.platform.tracking.UserMovieInteraction;
import com.movierec.platform.tracking.UserMovieInteractionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Person profiles and filmography. TMDB is the primary source when configured;
 * otherwise a local registry built from seeded credits plus JSONB aggregation
 * keeps the endpoints fully functional offline.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PersonService {

    private static final int TOP_MOVIES_LIMIT = 5;

    private final MovieCreditRepository creditRepository;
    private final CatalogMapper mapper;
    private final CatalogL1Cache l1Cache;
    private final TmdbClient tmdbClient;
    private final LocalPersonRegistry personRegistry;
    private final TmdbMediaUrlBuilder mediaUrlBuilder;
    private final UserMovieInteractionRepository interactionRepository;

    public ServiceResult<PersonDetailsDto> getPerson(long personId) {
        Optional<ServiceResult<PersonDetailsDto>> cached = l1Cache.get(CacheConfig.PERSONS, personId);
        if (cached.isPresent()) {
            return cached.get();
        }

        if (tmdbClient.isConfigured()) {
            try {
                Optional<ExternalPerson> external = tmdbClient.fetchPerson(personId);
                if (external.isPresent()) {
                    ServiceResult<PersonDetailsDto> result =
                            ServiceResult.ok(toDetails(external.get()));
                    l1Cache.put(CacheConfig.PERSONS, personId, result);
                    return result;
                }
            } catch (RuntimeException ex) {
                log.warn("TMDB person fetch failed for {}: {}", personId, ex.getMessage());
            }
        }

        List<PersonFilmographyProjection> filmography =
                creditRepository.findFilmographyByPersonId(personId);
        Optional<LocalPersonRegistry.PersonProfile> profile = personRegistry.find(personId);

        if (profile.isEmpty() && filmography.isEmpty()) {
            throw new PersonNotFoundException(personId);
        }

        PersonDetailsDto details = new PersonDetailsDto(
                personId,
                profile.map(LocalPersonRegistry.PersonProfile::name).orElse("Неизвестная персона"),
                profile.map(person -> mediaUrlBuilder.profile(person.photo())).orElse(null),
                profile.map(LocalPersonRegistry.PersonProfile::biography).orElse(null),
                profile.map(LocalPersonRegistry.PersonProfile::birthday).orElse(null),
                profile.map(LocalPersonRegistry.PersonProfile::knownForDepartment).orElse(null),
                filmography.stream()
                        .limit(TOP_MOVIES_LIMIT)
                        .map(movie -> new PersonTopMovieDto(
                                movie.getMovieId(), movie.getTitle(), movie.getReleaseYear(), movie.getRole()))
                        .toList());

        ServiceResult<PersonDetailsDto> result = ServiceResult.degraded(details);
        l1Cache.put(CacheConfig.PERSONS, personId, result);
        return result;
    }

    public ServiceResult<List<PersonMovieDto>> getPersonMovies(long personId, UUID authenticatedUserId) {
        ServiceResult<List<PersonMovieDto>> base = personMoviesBase(personId);
        if (authenticatedUserId == null) {
            return base;
        }

        List<Long> movieIds = base.data().stream().map(PersonMovieDto::id).toList();
        if (movieIds.isEmpty()) {
            return base;
        }
        Map<Long, UserMovieInteraction> interactions = interactionRepository
                .findByUserIdAndMovieIdIn(authenticatedUserId, movieIds)
                .stream()
                .collect(Collectors.toMap(UserMovieInteraction::getMovieId, Function.identity(), (first, ignored) -> first));
        if (interactions.isEmpty()) {
            return base;
        }

        List<PersonMovieDto> enriched = base.data().stream()
                .map(movie -> {
                    UserMovieInteraction interaction = interactions.get(movie.id());
                    return interaction == null
                            ? movie
                            : new PersonMovieDto(movie.id(), movie.title(), movie.originalTitle(),
                            movie.releaseYear(), movie.rating(), movie.posterUrl(), movie.role(),
                            interaction.getStatus().name(), interaction.getRating());
                })
                .toList();
        return new ServiceResult<>(enriched, base.degraded(), base.message());
    }

    private ServiceResult<List<PersonMovieDto>> personMoviesBase(long personId) {
        Optional<ServiceResult<List<PersonMovieDto>>> cached =
                l1Cache.get(CacheConfig.PERSON_MOVIES, personId);
        if (cached.isPresent()) {
            return cached.get();
        }

        if (tmdbClient.isConfigured()) {
            try {
                Optional<ExternalPerson> external = tmdbClient.fetchPerson(personId);
                if (external.isPresent()) {
                    List<PersonMovieDto> movies = external.get().filmography().stream()
                            .map(this::toPersonMovie)
                            .toList();
                    ServiceResult<List<PersonMovieDto>> result = ServiceResult.ok(movies);
                    l1Cache.put(CacheConfig.PERSON_MOVIES, personId, result);
                    return result;
                }
            } catch (RuntimeException ex) {
                log.warn("TMDB filmography fetch failed for {}: {}", personId, ex.getMessage());
            }
        }

        List<PersonFilmographyProjection> filmography =
                creditRepository.findFilmographyByPersonId(personId);
        if (filmography.isEmpty() && personRegistry.find(personId).isEmpty()) {
            throw new PersonNotFoundException(personId);
        }

        List<PersonMovieDto> movies = filmography.stream()
                .map(movie -> mapper.toPersonMovie(movie, null, null))
                .toList();
        ServiceResult<List<PersonMovieDto>> result = ServiceResult.degraded(movies);
        l1Cache.put(CacheConfig.PERSON_MOVIES, personId, result);
        return result;
    }

    private PersonDetailsDto toDetails(ExternalPerson person) {
        List<PersonTopMovieDto> topMovies = person.filmography().stream()
                .limit(TOP_MOVIES_LIMIT)
                .map(movie -> new PersonTopMovieDto(
                        movie.id(), movie.title(), movie.releaseYear(), movie.role()))
                .toList();
        return new PersonDetailsDto(
                person.id(),
                person.name(),
                mediaUrlBuilder.profile(person.photoPath()),
                person.biography(),
                person.birthday(),
                person.knownForDepartment(),
                topMovies);
    }

    private PersonMovieDto toPersonMovie(ExternalFilmographyItem movie) {
        return new PersonMovieDto(
                movie.id(),
                movie.title(),
                movie.originalTitle(),
                movie.releaseYear(),
                movie.rating(),
                mediaUrlBuilder.poster(movie.posterPath()),
                movie.role(),
                null,
                null);
    }
}
