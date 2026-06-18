package com.booking.booking.Repositories;

import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface RoomAvailabilityRepo extends JpaRepository<RoomAvailabilityEntity, UUID> {

    public RoomAvailabilityEntity findByRoomId(UUID roomId);

    public void deleteByRoomId(UUID roomId);

    @Modifying
    @Query(value = "UPDATE available_rooms SET active_status = :activeStatus WHERE room_id = :roomId",nativeQuery = true)
    void updateActiveStatusByRoomId(@Param("roomId") UUID roomId,
                                          @Param("activeStatus") String activeStatus);
}
