package com.movierec.platform.tracking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MovieReviewRepository extends JpaRepository<MovieReview, UUID> {

    List<MovieReview> findByMovieIdOrderByCreatedAtDesc(Long movieId);

    Optional<MovieReview> findFirstByUserIdAndMovieIdOrderByCreatedAtDesc(UUID userId, Long movieId);
}
