package com.booking.booking.Repositories;

import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.StayStatusEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRoomsRepo extends JpaRepository<BookingRoomsEntity, UUID> {

    List<BookingRoomsEntity> findByBookingId(UUID bookingId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE booking_rooms SET stay_status = :stayStatus WHERE booking_id = :bookingId",nativeQuery = true)
    int updateStayStatusByBookingId(@Param("bookingId") UUID bookingId, @Param("stayStatus") String stayStatus);


    @Query("SELECT b FROM BookingRoomsEntity b WHERE b.roomId = :roomId AND b.stayStatus = com.booking.booking.Enums.StayStatusEnums.UPCOMING")
    List<BookingRoomsEntity> findUpcomingBookingByRoomId(@Param("roomId") UUID roomId);

    @Query("SELECT DISTINCT b.bookingId FROM BookingRoomsEntity b WHERE b.roomId = :roomId AND b.stayStatus = com.booking.booking.Enums.StayStatusEnums.UPCOMING ORDER BY b.bookingId ASC")
    List<UUID> findUpcomingBookingIdsByRoomId(@Param("roomId") UUID roomId);

    @Query("SELECT DISTINCT b.bookingId FROM BookingRoomsEntity b WHERE b.roomId = :roomId AND b.stayStatus = com.booking.booking.Enums.StayStatusEnums.RESERVED ORDER BY b.bookingId ASC")
    List<UUID> findReservedBookingIdsByRoomId(@Param("roomId") UUID roomId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BookingRoomsEntity b WHERE b.bookingId = :bookingId AND b.roomId = :roomId")
    Optional<BookingRoomsEntity> findByBookingIdAndRoomIdForUpdate(@Param("bookingId") UUID bookingId, @Param("roomId") UUID roomId);

    Optional<BookingRoomsEntity> findByBookingIdAndRoomId(UUID bookingId, UUID roomId);
}
