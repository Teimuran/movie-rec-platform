package com.movierec.platform.catalog.repository;

import com.movierec.platform.catalog.entity.CachedMovie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CachedMovieRepository extends JpaRepository<CachedMovie, Long> {

    /**
     * Weighted Russian full-text search with an ILIKE safety net for partial
     * titles and original-language titles. Rank takes precedence over rating.
     */
    @Query(value = """
            SELECT *
            FROM cached_movies
            WHERE search_vector @@ websearch_to_tsquery('russian', :query)
               OR title ILIKE '%' || :query || '%'
               OR original_title ILIKE '%' || :query || '%'
            ORDER BY ts_rank(search_vector, websearch_to_tsquery('russian', :query)) DESC,
                     rating DESC NULLS LAST
            """,
            countQuery = """
            SELECT count(*)
            FROM cached_movies
            WHERE search_vector @@ websearch_to_tsquery('russian', :query)
               OR title ILIKE '%' || :query || '%'
               OR original_title ILIKE '%' || :query || '%'
            """,
            nativeQuery = true)
    Page<CachedMovie> searchByRussianFts(@Param("query") String query, Pageable pageable);

    List<CachedMovie> findAllByOrderByRatingDesc(Pageable pageable);

    List<CachedMovie> findByIdNotIn(Collection<Long> excludedIds);

    List<CachedMovie> findByCollectionIdOrderByReleaseYearAsc(Long collectionId);

    boolean existsByCollectionId(Long collectionId);

    List<CachedMovie> findByTitleIgnoreCase(String title);

    Optional<CachedMovie> findFirstByTitleIgnoreCaseAndReleaseYear(String title, Short releaseYear);
}
