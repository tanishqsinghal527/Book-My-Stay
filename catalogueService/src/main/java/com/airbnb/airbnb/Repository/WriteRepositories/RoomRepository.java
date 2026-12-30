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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RoomEntity r SET r.activeStatusEnums = com.airbnb.airbnb.Enums.ActiveStatusEnums.INACTIVE WHERE r.property.id = :propertyId")
    int updateRoomStatusToInactiveByPropertyId(@Param("propertyId") UUID propertyId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RoomEntity r WHERE r.id = :roomId")
    Optional<RoomEntity> findByIdForUpdate(@Param("roomId") UUID roomId);

    @Query("SELECT r.property.id FROM RoomEntity r WHERE r.id = :roomId")
    Optional<UUID> findPropertyIdByRoomId(@Param("roomId") UUID roomId);

    @Query("SELECT r.id FROM RoomEntity r WHERE r.property.id = :propertyId")
    List<UUID> getRoomIdByPropertyId(@Param("propertyId") UUID propertyId);

    Optional<RoomEntity> findByRoomTypeAndPropertyId(RoomTypeEnums roomType, UUID propertyId);

    @Query("SELECT COUNT(r) > 0 FROM RoomEntity r " +
            "LEFT JOIN r.roomImagesURL img " +
            "WHERE r.roomThumbnailImagePublicId = :publicId " +
            "OR img.publicId = :publicId")
    boolean existsByImagePublicId(@Param("publicId") String publicId);
}
