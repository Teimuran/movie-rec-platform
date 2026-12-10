package com.movierec.platform.rooms.repository;

import com.movierec.platform.rooms.RoomSessionStatus;
import com.movierec.platform.rooms.entity.RoomSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoomSessionRepository extends JpaRepository<RoomSession, UUID> {

    Optional<RoomSession> findByPinCodeIgnoreCase(String pinCode);

    boolean existsByPinCodeIgnoreCase(String pinCode);

    List<RoomSession> findByStatusAndExpiresAtBefore(RoomSessionStatus status, Instant now);
}
