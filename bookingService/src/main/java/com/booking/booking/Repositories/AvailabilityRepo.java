package com.booking.booking.Repositories;

import com.booking.booking.Entities.AvailabilityEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface AvailabilityRepo extends JpaRepository<AvailabilityEntity, UUID> {

    @Query(value = "SELECT * FROM availability WHERE room_id = :roomId AND no_of_rooms_left > 0 " +
            "AND date >= :fromDate AND date <= :toDate ORDER BY date ASC", nativeQuery = true)
    List<AvailabilityEntity> findAvailableDatesInWindow(@Param("roomId") UUID roomId,
                                                        @Param("fromDate") LocalDate fromDate,
                                                        @Param("toDate") LocalDate toDate);

    @Query(value = "SELECT * FROM availability WHERE room_id = :roomId AND no_of_rooms_left = 0 " +
            "AND date >= :fromDate AND date <= :toDate ORDER BY date ASC", nativeQuery = true)
    List<AvailabilityEntity> findBookedDatesInWindow(@Param("roomId") UUID roomId,
                                                     @Param("fromDate") LocalDate fromDate,
                                                     @Param("toDate") LocalDate toDate);

    @Query(value = "SELECT * FROM availability WHERE room_id = :roomId AND no_of_rooms_left > 0 ORDER BY date ASC"
            , nativeQuery = true)
    List<AvailabilityEntity> findAvailableDates(@Param("roomId") UUID roomId);


    @Query(value = "SELECT * FROM availability WHERE room_id = :roomId AND no_of_rooms_left = 0 ORDER BY date ASC"
            , nativeQuery = true)
    List<AvailabilityEntity> findBookedDates(@Param("roomId") UUID roomId);

    @Query(value = "SELECT * FROM availability where room_id= :roomId AND date BETWEEN :checkInDate AND " +
            ":checkOutDate And date != :checkOutDate AND no_of_rooms_left=0",nativeQuery = true)
    List<AvailabilityEntity> findBookedSlots(@Param("roomId") UUID roomId,
                                             @Param("checkInDate") LocalDate checkInDate,
                                             @Param("checkOutDate") LocalDate checkOutDate);


    @Query(value = "UPDATE availability SET no_of_rooms_left = no_of_rooms_left - :quantity WHERE room_id = :roomId AND " +
            "date >= :checkInDate AND date < :checkOutDate AND no_of_rooms_left >= :quantity", nativeQuery = true)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    int reserveInventory(@Param("roomId") UUID roomId,
                         @Param("checkInDate") LocalDate checkInDate,
                         @Param("checkOutDate") LocalDate checkOutDate,
                         @Param("quantity") int quantity);

    @Query(value = "UPDATE availability SET no_of_rooms_left = no_of_rooms_left + :quantity WHERE room_id = :roomId " +
            "AND date >= :checkInDate AND date < :checkOutDate AND no_of_rooms_left + :quantity <= :maxStock", nativeQuery = true)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    int releaseReservationBounded(@Param("roomId") UUID roomId,
                                  @Param("checkInDate") LocalDate checkInDate,
                                  @Param("checkOutDate") LocalDate checkOutDate,
                                  @Param("quantity") int quantity,
                                  @Param("maxStock") int maxStock);

    @Modifying(flushAutomatically = true)
    @Query(value = "INSERT INTO availability (id, created_at, updated_at, room_id, date, no_of_rooms_left) " +
            "VALUES (:id, CURDATE(), CURDATE(), :roomId, :date, :noOfRoomsLeft) " +
            "ON DUPLICATE KEY UPDATE no_of_rooms_left = no_of_rooms_left", nativeQuery = true)
    int insertMissingDateIgnore(@Param("id") UUID id,
                                @Param("roomId") UUID roomId,
                                @Param("date") LocalDate date,
                                @Param("noOfRoomsLeft") int noOfRoomsLeft);

    @Query(value = "UPDATE availability SET no_of_rooms_left = no_of_rooms_left + :quantity WHERE room_id = :roomId " +
            "AND date >= :checkInDate AND date < :checkOutDate", nativeQuery = true)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    int releaseReservation(@Param("roomId") UUID roomId,
                           @Param("checkInDate") LocalDate checkInDate,
                           @Param("checkOutDate") LocalDate checkOutDate,
                           @Param("quantity") int quantity);

    AvailabilityEntity findByRoomIdAndDate(UUID roomId,LocalDate date);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AvailabilityEntity a WHERE a.roomId = :roomId AND a.date >= :fromDate ORDER BY a.date ASC")
    List<AvailabilityEntity> findFutureByRoomIdForUpdate(@Param("roomId") UUID roomId,
                                                         @Param("fromDate") LocalDate fromDate);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM AvailabilityEntity a WHERE a.roomId = :roomId AND a.date >= :fromDate")
    int deleteFutureByRoomId(@Param("roomId") UUID roomId,
                             @Param("fromDate") LocalDate fromDate);

    @Modifying
    @Query(value = "INSERT INTO availability (id, created_at, updated_at, room_id, date, no_of_rooms_left) " +
            "SELECT UUID_TO_BIN(UUID()), CURDATE(), CURDATE(), ar.room_id, :date, ar.total_no_of_rooms FROM available_rooms ar " +
            "WHERE ar.active_status = 'ACTIVE' AND NOT EXISTS (SELECT 1 FROM availability a WHERE a.room_id = ar.room_id" +
            " AND a.date = :date)"
            , nativeQuery = true)
    void updateAvailability(@Param("date") LocalDate date);
}
