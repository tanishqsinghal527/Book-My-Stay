package com.booking.booking.Services.BookingService;

import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Repositories.BookingRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingExpiryScheduler {

    private final BookingRepo bookingRepo;
    private final IBookingService bookingService;

    @Scheduled(fixedDelay = 15000)
    public void expireOverdueReservations() {
        List<UUID> overdueIds = bookingRepo.findExpiredReservedBookingIds(
                BookingStatusEnums.RESERVED, Instant.now(), PageRequest.of(0, 50));
        for (UUID bookingId : overdueIds) {
            try {
                bookingService.cancelBookingReservation(bookingId);
            } catch (Exception e) {
                log.error("Failed to expire overdue reservation {}", bookingId, e);
            }
        }
        // Surface legacy pre-migration RESERVED rows lacking reservedUntil for reconciliation (B01)
        List<UUID> legacyIds = bookingRepo.findLegacyReservedBookingIdsWithoutDeadline(
                BookingStatusEnums.RESERVED, LocalDate.now(), PageRequest.of(0, 50));
        if (!legacyIds.isEmpty()) {
            log.warn("Found {} legacy RESERVED booking(s) without reservedUntil requiring reconciliation: {}",
                    legacyIds.size(), legacyIds);
        }
    }
}
