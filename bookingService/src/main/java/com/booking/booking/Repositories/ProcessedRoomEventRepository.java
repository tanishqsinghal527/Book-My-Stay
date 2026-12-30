package com.booking.booking.Repositories;

import com.booking.booking.Entities.ProcessedRoomEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface ProcessedRoomEventRepository extends JpaRepository<ProcessedRoomEventEntity, UUID> {

    @Modifying(flushAutomatically = true)
    @Query(value = "INSERT IGNORE INTO processed_room_events (event_id, room_id, processed_at) " +
            "VALUES (:eventId, :roomId, :processedAt)", nativeQuery = true)
    int insertIgnoreReceipt(@Param("eventId") UUID eventId,
                            @Param("roomId") UUID roomId,
                            @Param("processedAt") Instant processedAt);
}
