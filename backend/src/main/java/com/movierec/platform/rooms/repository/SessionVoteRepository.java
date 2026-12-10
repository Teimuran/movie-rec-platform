package com.movierec.platform.rooms.repository;

import com.movierec.platform.rooms.VoteType;
import com.movierec.platform.rooms.entity.SessionVote;
import com.movierec.platform.rooms.entity.SessionVoteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionVoteRepository extends JpaRepository<SessionVote, SessionVoteId> {

    boolean existsByParticipantIdAndDeckMovieId(UUID participantId, UUID deckMovieId);

    Optional<SessionVote> findByParticipantIdAndDeckMovieId(UUID participantId, UUID deckMovieId);

    long countByDeckMovieIdAndVote(UUID deckMovieId, VoteType vote);

    List<SessionVote> findByParticipantId(UUID participantId);

    @Query("""
            SELECT v
            FROM SessionVote v, SessionMovieDeck d
            WHERE v.deckMovieId = d.id
              AND d.sessionId = :sessionId
            """)
    List<SessionVote> findBySessionId(@Param("sessionId") UUID sessionId);

    @Query("""
            SELECT COUNT(v)
            FROM SessionVote v, SessionMovieDeck d
            WHERE v.deckMovieId = d.id
              AND d.sessionId = :sessionId
            """)
    long countBySessionId(@Param("sessionId") UUID sessionId);
}
