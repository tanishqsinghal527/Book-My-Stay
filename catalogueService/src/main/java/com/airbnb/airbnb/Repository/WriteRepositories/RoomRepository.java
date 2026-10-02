package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoomRepository extends JpaRepository<RoomEntity, UUID> {

    @Modifying
    @Query(value = "UPDATE room SET active_status_enums = 'INACTIVE' where property_id = :propertyId",nativeQuery = true)
    int updateRoomStatusToInactiveByPropertyId(@Param("propertyId") UUID propertyId);

    @Query(value = "SELECT room_id from ROOM where property_id= :propertyId",nativeQuery = true)
    List<UUID> getRoomIdByPropertyId(@Param("propertyId") UUID propertyId);

    Optional<RoomEntity> findByRoomTypeAndPropertyId(RoomTypeEnums roomType, UUID propertyId);
}
