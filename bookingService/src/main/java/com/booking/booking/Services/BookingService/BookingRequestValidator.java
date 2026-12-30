package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.PriceCalculationReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.RoomPriceCalculationReqDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Exceptions.InvalidBookingException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class BookingRequestValidator {

    private static final int MAX_ROOMS_PER_LINE = 100;
    public static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;

    public String normalizeAndValidateIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        String trimmed = idempotencyKey.trim();
        if (trimmed.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new InvalidBookingException("Idempotency key length must not exceed " + MAX_IDEMPOTENCY_KEY_LENGTH + " characters");
        }
        return trimmed;
    }

    public Set<UUID> validateCreateStructure(ReserveReqDTO dto) {
        if (dto == null || dto.getPropertyId() == null || dto.getRooms() == null || dto.getRooms().isEmpty()) {
            throw new InvalidBookingException("propertyId and at least one room are required");
        }
        Set<UUID> roomIds = new HashSet<>();
        for (ReserveRoomReqDTO room : dto.getRooms()) {
            if (room == null || room.getRoomId() == null) {
                throw new InvalidBookingException("roomId is required for every room item");
            }
            if (!roomIds.add(room.getRoomId())) {
                throw new InvalidBookingException("Duplicate roomId in booking request: " + room.getRoomId());
            }
        }
        return roomIds;
    }

    public Set<UUID> validatePriceStructure(PriceCalculationReqDTO dto) {
        if (dto == null || dto.getPropertyId() == null || dto.getRooms() == null || dto.getRooms().isEmpty()) {
            throw new InvalidBookingException("propertyId and at least one room are required");
        }
        Set<UUID> roomIds = new HashSet<>();
        for (RoomPriceCalculationReqDTO room : dto.getRooms()) {
            if (room == null || room.getRoomId() == null) {
                throw new InvalidBookingException("roomId is required for every room item");
            }
            if (!roomIds.add(room.getRoomId())) {
                throw new InvalidBookingException("Duplicate roomId in price calculation request: " + room.getRoomId());
            }
        }
        return roomIds;
    }

    public void validateRoomStay(
            LocalDate checkInDate,
            LocalDate checkOutDate,
            int noOfRooms,
            int noOfAdults,
            int noOfChildren,
            int noOfInfants,
            RoomResDTO room,
            LocalDate today) {
        if (room == null || room.getRoomId() == null) {
            throw new InvalidBookingException("Room details are missing");
        }
        if (checkInDate == null || checkOutDate == null) {
            throw new InvalidBookingException("checkInDate and checkOutDate are required");
        }
        if (checkInDate.isBefore(today)) {
            throw new InvalidBookingException("checkInDate cannot be in the past");
        }
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new InvalidBookingException("checkOutDate must be after checkInDate");
        }
        if (noOfRooms <= 0 || noOfRooms > MAX_ROOMS_PER_LINE) {
            throw new InvalidBookingException("noOfRooms must be between 1 and " + MAX_ROOMS_PER_LINE);
        }
        if (noOfAdults <= 0 || noOfChildren < 0 || noOfInfants < 0) {
            throw new InvalidBookingException("Guest counts are invalid");
        }
        long maxAdults = (long) room.getMaxAdults() * noOfRooms;
        long maxChildren = (long) room.getMaxChildren() * noOfRooms;
        long maxInfants = (long) room.getMaxInfants() * noOfRooms;
        if (noOfAdults > maxAdults || noOfChildren > maxChildren || noOfInfants > maxInfants) {
            throw new InvalidBookingException("Guest count exceeds capacity for room " + room.getRoomId());
        }
    }
}
