package com.movierec.platform.rooms.entity;

import com.movierec.platform.rooms.VoteType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Vote row in the monthly range-partitioned {@code session_votes} table. The
 * partition key {@code created_at} is part of the composite primary key.
 */
@Entity
@Table(name = "session_votes")
@IdClass(SessionVoteId.class)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionVote {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Id
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "participant_id", nullable = false)
    private UUID participantId;

    @Column(name = "deck_movie_id", nullable = false)
    private UUID deckMovieId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote", nullable = false, length = 16)
    private VoteType vote;
}
