package com.booking.booking.Repositories;

import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RoomAvailabilityRepo extends JpaRepository<RoomAvailabilityEntity, UUID> {

    public RoomAvailabilityEntity findByRoomId(UUID roomId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RoomAvailabilityEntity r WHERE r.roomId = :roomId")
    Optional<RoomAvailabilityEntity> findByRoomIdForUpdate(@Param("roomId") UUID roomId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM RoomAvailabilityEntity r WHERE r.roomId = :roomId")
    int deleteByRoomId(@Param("roomId") UUID roomId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RoomAvailabilityEntity r SET r.activeStatus = :activeStatus WHERE r.roomId = :roomId")
    int updateActiveStatusByRoomId(@Param("roomId") UUID roomId,
                                   @Param("activeStatus") ActiveStatusEnums activeStatus);
}
