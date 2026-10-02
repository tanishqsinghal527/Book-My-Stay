package com.booking.booking.Services.BookingService;

import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.AccessDeniedException;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
import com.booking.booking.Services.IPriceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BookingModifyingService implements IBookingModifyService {

    private final BookingRoomsRepo bookingRoomsRepo;
    private final BookingRepo bookingRepo;
    private final IPriceService priceService;

    @Override
    public String checkIn(UUID hostId,UUID bookingId,UUID roomId){
        BookingEntity booking=bookingRepo.findById(bookingId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId+" not found"));
        if(booking.getHostId()!=hostId){
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRoom=bookingRoomsRepo.findByBookingIdAndRoomId(bookingId,roomId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId +"and roomId:"+ roomId+" not found"));
        if(bookingRoom.getStayStatus()==StayStatusEnums.ONGOING){
            throw new InvalidBookingException("Already checked in");
        }
        if (bookingRoom.getStayStatus() == StayStatusEnums.CANCELLED) {
            throw new InvalidBookingException("Cannot check in to a cancelled booking");
        }
        if(bookingRoom.getStayStatus()!=StayStatusEnums.UPCOMING){
            throw new InvalidBookingException("Only confirmed upcoming bookings can be checked in");
        }
        LocalDate checkInDate=bookingRoom.getCheckInDate();
        LocalDate checkOutDate=bookingRoom.getCheckOutDate();
        LocalDate today=LocalDate.now();
        if(today.isBefore(checkInDate) || !today.isBefore(checkOutDate)){
            throw new InvalidBookingException("can't checkIn before the actual checkInDate or after the checkOutDate");
        }
        bookingRoom.setStayStatus(StayStatusEnums.ONGOING);
        bookingRoomsRepo.save(bookingRoom);
        return "CheckIn successfully. Enjoy Your stay!!";
    }

    @Override
    public String checkOut(UUID hostId,UUID bookingId,UUID roomId){
        BookingEntity booking=bookingRepo.findById(bookingId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId+" not found"));
        if(booking.getHostId()!=hostId){
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRoom=bookingRoomsRepo.findByBookingIdAndRoomId(bookingId,roomId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId +"and roomId:"+ roomId+" not found"));
        if(bookingRoom.getStayStatus()==StayStatusEnums.COMPLETED){
            throw new InvalidBookingException("Already checked out");
        }
        if(bookingRoom.getStayStatus()!=StayStatusEnums.ONGOING){
            throw new InvalidBookingException("Only checked in bookings can be checked out");
        }
        LocalDate checkInDate=bookingRoom.getCheckInDate();
        LocalDate checkOutDate=bookingRoom.getCheckOutDate();
        LocalDate today=LocalDate.now();
        if(checkOutDate.isBefore(today) || today.isBefore(checkInDate)){
            throw new InvalidBookingException("can't checkOut before the checkInDate or after the checkOutDate");
        }
        bookingRoom.setStayStatus(StayStatusEnums.COMPLETED);
        bookingRoomsRepo.save(bookingRoom);
        return "CheckOut successfully. Hope you enjoy your stay!!";
    }

    // convenience fee will not be refunded
    // booking Entity mein cancel mark krne ki koi need nhi as vo sirf ye store krega ki booking confirmed hui thi ya nhi
    @Override
    @Transactional
    public String cancelRoomByGuest(UUID guestId,UUID bookingId,UUID roomId){
        BookingEntity booking=bookingRepo.findById(bookingId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId+" not found"));
        if(booking.getGuestId()!=guestId){
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRooms=bookingRoomsRepo.findByBookingIdAndRoomId(bookingId,roomId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId +"and roomId:"+ roomId+" not found"));
        return  cancelRoom(bookingRooms);
    }

    @Override
    @Transactional
    public String cancelRoomByHost(UUID hostId,UUID bookingId,UUID roomId){
        BookingEntity booking=bookingRepo.findById(bookingId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId+" not found"));
        if(booking.getHostId()!=hostId){
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRooms=bookingRoomsRepo.findByBookingIdAndRoomId(bookingId,roomId)
                .orElseThrow(()->new NotFoundException("booked room with booking id: "+bookingId +"and roomId:"+ roomId+" not found"));
        return cancelRoom(bookingRooms);

    }

    @Transactional
    private String cancelRoom(BookingRoomsEntity bookingRooms){
        if(bookingRooms.getStayStatus()==StayStatusEnums.CANCELLED){
            return "booking already cancelled";
        }
        if(bookingRooms.getStayStatus()!=StayStatusEnums.UPCOMING){
            return "only upcoming bookings can be cancelled" ;
        }
        bookingRooms.setStayStatus(StayStatusEnums.CANCELLED);
        double pricePerNight=bookingRooms.getPricePerNight();
        double gstPercentage=bookingRooms.getGst();
        int noOfRooms= bookingRooms.getNoOfRooms();
        long totalNights=ChronoUnit.DAYS.between(bookingRooms.getCheckInDate(),bookingRooms.getCheckOutDate());
        double refundAmount=priceService.calculateRefundAmount(noOfRooms,pricePerNight,totalNights,gstPercentage);
        bookingRoomsRepo.save(bookingRooms);
        // TODO:  SEND EMAIL AND INITIATE REFUND
        return "Cancelled Successfully";
    }


    @Override
    public void cancelBookingByRoomId(UUID roomId){
        List<BookingRoomsEntity> bookings=bookingRoomsRepo.findUpcomingBookingByRoomId(roomId);
        for(BookingRoomsEntity booking : bookings){
            cancelRoom(booking);
        }
    }

}
