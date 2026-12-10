package com.movierec.platform.tracking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface UserMovieInteractionRepository extends JpaRepository<UserMovieInteraction, UUID> {

    List<UserMovieInteraction> findByUserIdOrderByUpdatedAtDesc(UUID userId);

    List<UserMovieInteraction> findByUserIdAndStatusOrderByUpdatedAtDesc(UUID userId, MovieListStatus status);

    Optional<UserMovieInteraction> findByUserIdAndMovieId(UUID userId, Long movieId);

    List<UserMovieInteraction> findByUserIdAndMovieIdIn(UUID userId, Collection<Long> movieIds);

    /**
     * Implicit taste source: explicit high rating OR favorite marker.
     */
    @Query("""
            SELECT i
            FROM UserMovieInteraction i
            WHERE i.userId = :userId
              AND (i.rating >= 8
                   OR i.status = com.movierec.platform.tracking.MovieListStatus.FAVORITE)
            ORDER BY i.updatedAt DESC
            """)
    List<UserMovieInteraction> findPositiveInteractionsByUserId(@Param("userId") UUID userId);

    @Query("SELECT i.movieId FROM UserMovieInteraction i WHERE i.userId = :userId")
    Set<Long> findInteractedMovieIdsByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT DISTINCT i.movieId
            FROM UserMovieInteraction i
            WHERE i.userId IN :userIds
              AND i.status = com.movierec.platform.tracking.MovieListStatus.WATCHED
            """)
    Set<Long> findWatchedMovieIdsByUserIds(@Param("userIds") Collection<UUID> userIds);
}
