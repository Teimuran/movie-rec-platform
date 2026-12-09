package com.movierec.platform.catalog.seed;

import com.movierec.platform.catalog.dto.DirectorDto;
import com.movierec.platform.catalog.dto.FullCastMemberDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.entity.MovieCredit;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory local fallback for person profiles. Rich seed biographies are
 * merged with names, photos and roles discovered in cached credits, so person
 * endpoints work without any external API key.
 */
@Component
public class LocalPersonRegistry {

    private final Map<Long, PersonProfile> profiles = new ConcurrentHashMap<>();

    public void replaceSeedProfiles(Iterable<PersonSeed> seeds) {
        profiles.clear();
        for (PersonSeed seed : seeds) {
            if (seed.id() != null) {
                profiles.put(seed.id(), new PersonProfile(
                        seed.id(), seed.name(), seed.photo(), seed.biography(),
                        seed.birthday(), seed.knownForDepartment()));
            }
        }
    }

    public void indexCatalogMovies(Iterable<CachedMovie> movies, Iterable<MovieCredit> credits) {
        Map<Long, MovieCredit> creditByMovie = new HashMap<>();
        for (MovieCredit credit : credits) {
            creditByMovie.put(credit.getMovieId(), credit);
        }

        for (CachedMovie movie : movies) {
            MovieCredit credit = creditByMovie.get(movie.getId());
            if (credit != null) {
                indexCredits(credit);
            } else if (movie.getTopCast() != null) {
                movie.getTopCast().forEach(member ->
                        merge(new PersonProfile(member.id(), member.name(), member.photo(),
                                null, null, "Acting")));
            }
        }
    }

    public Optional<PersonProfile> find(Long personId) {
        return Optional.ofNullable(profiles.get(personId));
    }

    private void indexCredits(MovieCredit credit) {
        if (credit.getCastData() != null) {
            for (FullCastMemberDto member : credit.getCastData()) {
                merge(new PersonProfile(member.id(), member.name(), member.photo(), null, null, "Acting"));
            }
        }

        if (credit.getCrewData() != null) {
            for (DirectorDto director : credit.getCrewData().directors()) {
                merge(new PersonProfile(director.id(), director.name(), director.photo(), null, null, "Directing"));
            }
            credit.getCrewData().writers().forEach(member ->
                    merge(new PersonProfile(member.id(), member.name(), null, null, null, "Writing")));
            credit.getCrewData().producers().forEach(member ->
                    merge(new PersonProfile(member.id(), member.name(), null, null, null, "Production")));
            credit.getCrewData().composers().forEach(member ->
                    merge(new PersonProfile(member.id(), member.name(), null, null, null, "Sound")));
            credit.getCrewData().camera().forEach(member ->
                    merge(new PersonProfile(member.id(), member.name(), null, null, null, "Camera")));
        }
    }

    private void merge(PersonProfile candidate) {
        if (candidate.id() == null) {
            return;
        }
        profiles.merge(candidate.id(), candidate, (existing, incoming) -> new PersonProfile(
                existing.id(),
                prefer(existing.name(), incoming.name()),
                prefer(existing.photo(), incoming.photo()),
                prefer(existing.biography(), incoming.biography()),
                prefer(existing.birthday(), incoming.birthday()),
                prefer(existing.knownForDepartment(), incoming.knownForDepartment())));
    }

    private String prefer(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    public record PersonProfile(
            Long id,
            String name,
            String photo,
            String biography,
            String birthday,
            String knownForDepartment
    ) {
    }
}
