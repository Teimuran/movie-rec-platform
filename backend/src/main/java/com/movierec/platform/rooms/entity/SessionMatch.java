package com.movierec.platform.rooms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "session_matches")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false, unique = true)
    private UUID sessionId;

    @Column(name = "matched_movie_id", nullable = false)
    private Long matchedMovieId;

    @Column(name = "matched_at", nullable = false)
    @Builder.Default
    private Instant matchedAt = Instant.now();
}
