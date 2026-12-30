package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Exceptions.InvalidBookingException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class BookingRequestValidator {

    private static final int MAX_ROOMS_PER_LINE = 100;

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
