package com.movierec.platform.catalog.repository;

import com.movierec.platform.catalog.entity.MovieCredit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieCreditRepository extends JpaRepository<MovieCredit, Long> {

    /**
     * Aggregates a person's roles directly from JSONB cast/crew arrays. Director
     * is prioritised over other crew roles and acting.
     */
    @Query(value = """
            SELECT m.id                AS "movieId",
                   m.title             AS "title",
                   m.original_title    AS "originalTitle",
                   m.release_year      AS "releaseYear",
                   m.rating            AS "rating",
                   m.poster_path       AS "posterPath",
                   COALESCE(
                       (SELECT 'Director'::text
                        FROM jsonb_array_elements(c.crew_data -> 'directors') e
                        WHERE (e ->> 'id')::bigint = :personId
                        LIMIT 1),
                       (SELECT 'Writer'::text
                        FROM jsonb_array_elements(c.crew_data -> 'writers') e
                        WHERE (e ->> 'id')::bigint = :personId
                        LIMIT 1),
                       (SELECT 'Producer'::text
                        FROM jsonb_array_elements(c.crew_data -> 'producers') e
                        WHERE (e ->> 'id')::bigint = :personId
                        LIMIT 1),
                       (SELECT 'Composer'::text
                        FROM jsonb_array_elements(c.crew_data -> 'composers') e
                        WHERE (e ->> 'id')::bigint = :personId
                        LIMIT 1),
                       (SELECT 'Camera'::text
                        FROM jsonb_array_elements(c.crew_data -> 'camera') e
                        WHERE (e ->> 'id')::bigint = :personId
                        LIMIT 1),
                       (SELECT 'Actor'::text
                        FROM jsonb_array_elements(c.cast_data) e
                        WHERE (e ->> 'id')::bigint = :personId
                        LIMIT 1)
                   )                   AS "role"
            FROM cached_movies m
                     JOIN movie_credits c ON c.movie_id = m.id
            WHERE EXISTS (SELECT 1
                          FROM jsonb_array_elements(c.crew_data -> 'directors') e
                          WHERE (e ->> 'id')::bigint = :personId)
               OR EXISTS (SELECT 1
                          FROM jsonb_array_elements(c.crew_data -> 'writers') e
                          WHERE (e ->> 'id')::bigint = :personId)
               OR EXISTS (SELECT 1
                          FROM jsonb_array_elements(c.crew_data -> 'producers') e
                          WHERE (e ->> 'id')::bigint = :personId)
               OR EXISTS (SELECT 1
                          FROM jsonb_array_elements(c.crew_data -> 'composers') e
                          WHERE (e ->> 'id')::bigint = :personId)
               OR EXISTS (SELECT 1
                          FROM jsonb_array_elements(c.crew_data -> 'camera') e
                          WHERE (e ->> 'id')::bigint = :personId)
               OR EXISTS (SELECT 1
                          FROM jsonb_array_elements(c.cast_data) e
                          WHERE (e ->> 'id')::bigint = :personId)
            ORDER BY m.release_year DESC NULLS LAST,
                     m.rating DESC NULLS LAST
            """, nativeQuery = true)
    List<PersonFilmographyProjection> findFilmographyByPersonId(@Param("personId") Long personId);
}
