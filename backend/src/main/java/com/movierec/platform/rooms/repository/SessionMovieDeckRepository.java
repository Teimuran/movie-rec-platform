package com.movierec.platform.rooms.repository;

import com.movierec.platform.rooms.entity.SessionMovieDeck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionMovieDeckRepository extends JpaRepository<SessionMovieDeck, UUID> {

    List<SessionMovieDeck> findBySessionIdOrderBySequenceOrderAsc(UUID sessionId);

    Optional<SessionMovieDeck> findByIdAndSessionId(UUID id, UUID sessionId);

    long countBySessionId(UUID sessionId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM SessionMovieDeck d WHERE d.sessionId = :sessionId")
    void deleteBySessionId(@Param("sessionId") UUID sessionId);
}
