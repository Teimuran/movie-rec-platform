package com.movierec.platform.rooms.repository;

import com.movierec.platform.rooms.entity.SessionMatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionMatchRepository extends JpaRepository<SessionMatch, UUID> {

    Optional<SessionMatch> findBySessionId(UUID sessionId);

    boolean existsBySessionId(UUID sessionId);
}
