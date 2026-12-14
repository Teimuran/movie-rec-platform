package com.movierec.platform.integration.tmdb;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.integration.tmdb.dto.TmdbDtos;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TmdbDtosTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void mapsSnakeCaseMoviePayloadWithCreditsImagesAndVideos() throws Exception {
        String json = """
                {
                  "id": 157336,
                  "title": "Интерстеллар",
                  "original_title": "Interstellar",
                  "overview": "Описание",
                  "release_date": "2014-11-05",
                  "vote_average": 8.6,
                  "poster_path": "/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg",
                  "backdrop_path": "/xJHokMbljvjADYdit5fK5VQsXEG.jpg",
                  "genres": [{"id": 878, "name": "Фантастика"}],
                  "belongs_to_collection": null,
                  "credits": {
                    "cast": [{"id": 10297, "name": "Мэттью Макконахи", "character": "Купер", "profile_path": "/eSJ.jpg", "order": 0}],
                    "crew": [{"id": 525, "name": "Кристофер Нолан", "job": "Director", "department": "Directing", "profile_path": "/x.jpg"}]
                  },
                  "images": {
                    "backdrops": [{"file_path": "/b.jpg", "width": 1920, "height": 1080, "aspect_ratio": 1.78, "iso_639_1": "ru"}]
                  },
                  "videos": {
                    "results": [{"key": "zSWdZVtXT7E", "site": "YouTube", "type": "Trailer", "official": true, "iso_639_1": "ru"}]
                  },
                  "release_dates": {
                    "results": [
                      {"iso_3166_1": "RU", "release_dates": [{"certification": "16+", "type": 3}]}
                    ]
                  }
                }
                """;

        TmdbDtos.Movie movie = objectMapper.readValue(json, TmdbDtos.Movie.class);

        assertThat(movie.id()).isEqualTo(157336L);
        assertThat(movie.originalTitle()).isEqualTo("Interstellar");
        assertThat(movie.releaseDate()).isEqualTo("2014-11-05");
        assertThat(movie.credits().cast().get(0).profilePath()).isEqualTo("/eSJ.jpg");
        assertThat(movie.credits().crew().get(0).job()).isEqualTo("Director");
        assertThat(movie.images().backdrops().get(0).language()).isEqualTo("ru");
        assertThat(movie.videos().results().get(0).key()).isEqualTo("zSWdZVtXT7E");
        assertThat(movie.releaseDates().results().get(0).countryCode()).isEqualTo("RU");
        assertThat(movie.releaseDates().results().get(0).releaseDates().get(0).certification())
                .isEqualTo("16+");
    }

    @Test
    void mapsPersonCombinedCredits() throws Exception {
        String json = """
                {
                  "id": 525,
                  "name": "Кристофер Нолан",
                  "biography": "Биография",
                  "birthday": "1970-07-30",
                  "profile_path": "/x.jpg",
                  "known_for_department": "Directing",
                  "combined_credits": {
                    "cast": [],
                    "crew": [{"id": 157336, "title": "Интерстеллар", "original_title": "Interstellar",
                              "release_date": "2014-11-05", "vote_average": 8.6,
                              "poster_path": "/g.jpg", "job": "Director", "department": "Directing"}]
                  }
                }
                """;

        TmdbDtos.Person person = objectMapper.readValue(json, TmdbDtos.Person.class);

        assertThat(person.id()).isEqualTo(525L);
        assertThat(person.birthday()).isEqualTo("1970-07-30");
        assertThat(person.combinedCredits().crew().get(0).job()).isEqualTo("Director");
        assertThat(person.combinedCredits().crew().get(0).releaseDate()).isEqualTo("2014-11-05");
    }
}
