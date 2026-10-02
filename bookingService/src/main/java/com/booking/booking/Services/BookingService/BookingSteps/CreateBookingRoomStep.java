package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.DTO.ContextDTO.CreateBookingRoomContextDTO;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateBookingRoomStep implements IStep{

    private final BookingRoomsRepo bookingRoomsRepo;
    private final BookingRepo bookingRepo;


    @Override
    public boolean execute(HashMap<ContextEnums, Object> context) {
        UUID bookingId=(UUID) context.get(ContextEnums.bookingId);
        List<CreateBookingRoomContextDTO> ll=(List<CreateBookingRoomContextDTO>)(context.get(ContextEnums.createBookingRoomContextDTO));
        List<BookingRoomsEntity> entities=new ArrayList<>();
        for(CreateBookingRoomContextDTO l:ll){
            BookingRoomsEntity entity=createBookingRoomEntity(l);
            entities.add(entity);
        }
        BookingEntity entity=bookingRepo.findById(bookingId)
                .orElseThrow(()->new NotFoundException("Booking with Id: "+bookingId+" not found"));
        bookingRoomsRepo.saveAll(entities);
        return true;
    }


    private BookingRoomsEntity createBookingRoomEntity(CreateBookingRoomContextDTO dto) {
        return BookingRoomsEntity.builder()
                .bookingId(dto.getBookingId())
                .propertyName(dto.getPropertyName())
                .propertyThumbnailImage(dto.getPropertyThumbnailImage())
                .state(dto.getState())
                .city(dto.getCity())
                .roomId(dto.getRoomId())
                .roomType(dto.getRoomType())
                .roomThumbnailImage(dto.getRoomThumbnailImage())
                .checkInDate(dto.getCheckInDate())
                .checkOutDate(dto.getCheckOutDate())
                .checkInTime(dto.getCheckInTime())
                .checkOutTime(dto.getCheckOutTime())
                .guestName(dto.getGuestName())
                .guestContactNumber(dto.getGuestContactNumber())
                .guestEmailId(dto.getGuestEmailId())
                .noOfRooms(dto.getNoOfRooms())
                .noOfInfants(dto.getNoOfInfants())
                .noOfAdults(dto.getNoOfAdults())
                .noOfChildren(dto.getNoOfChildren())
                .pricePerNight(dto.getPricePerNight())
                .gst(dto.getGst())
                .build();
    }
}
