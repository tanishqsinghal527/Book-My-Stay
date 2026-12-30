package com.booking.booking.Repositories;

import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Enums.BookingStatusEnums;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepo extends JpaRepository<BookingEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BookingEntity b WHERE b.id = :bookingId")
    Optional<BookingEntity> findByIdForUpdate(@Param("bookingId") UUID bookingId);

    @Query("SELECT b.id FROM BookingEntity b WHERE b.bookingStatus = :status AND b.reservedUntil IS NOT NULL AND b.reservedUntil <= :now ORDER BY b.reservedUntil ASC")
    List<UUID> findExpiredReservedBookingIds(
            @Param("status") BookingStatusEnums status,
            @Param("now") Instant now,
            Pageable pageable);

    @Query("SELECT b.id FROM BookingEntity b WHERE b.bookingStatus = :status AND b.reservedUntil IS NULL AND b.createdAt < :beforeDate ORDER BY b.createdAt ASC")
    List<UUID> findLegacyReservedBookingIdsWithoutDeadline(
            @Param("status") BookingStatusEnums status,
            @Param("beforeDate") LocalDate beforeDate,
            Pageable pageable);

    Optional<BookingEntity> findByGuestIdAndIdempotencyKey(UUID guestId, String idempotencyKey);

    List<BookingEntity> findByBookingStatusAndCreatedAtBefore(BookingStatusEnums status, LocalDate date);
}
