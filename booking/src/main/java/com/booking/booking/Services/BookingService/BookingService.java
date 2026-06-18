package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.*;
import com.booking.booking.DTO.ContextDTO.CreateBookingContextDTO;
import com.booking.booking.DTO.ContextDTO.CreateBookingRoomContextDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveResDTO;
import com.booking.booking.Enums.*;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Gateway.IGateway;
import com.booking.booking.Mapper.BookingResMapper;
import com.booking.booking.Mapper.ContextMapper;
import com.booking.booking.Services.BookingService.BookingSteps.IStep;
import com.booking.booking.Services.IPriceService;
import com.booking.booking.Services.IPropertyService;
import com.booking.booking.Services.PriceService;
import com.booking.booking.Services.Publisher.PublishToRedis;
import com.booking.booking.Util.IPriceUtil;
import com.booking.booking.Util.PriceUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService implements IBookingService{

    private final HashMap<BookingStepEnum, IStep> stepMap;
    private final ContextMapper contextMapper;
    private final BookingResMapper bookingResMapper;
    private final PublishToRedis publishToRedis;
    private final IPropertyService propertyService;
    private final IPriceService priceService;
    private final IPriceUtil priceUtil;




    @Transactional
    @Override
    public ReserveResDTO createBooking(UUID guestId,ReserveReqDTO dto){
        // return only if property has room and they are available for booking
        // no need to check for roomAvailability to be active as if it is inactive than room by default will be inactive
        PropertyResDTO property=propertyService.findPropertyById(dto.getPropertyId());
        log.info("property found successfully");
        HashSet<UUID> requestedRoomIds=new HashSet<>();
        for(ReserveRoomReqDTO room : dto.getRooms()){
            requestedRoomIds.add(room.getRoomId());
        }
        HashMap<UUID,RoomResDTO> requestedRooms=propertyService.validateAndGetRequestedRooms(requestedRoomIds,property.getRooms());
        log.info("validated");
        //  Checking Availability and Reserve Room
        for(ReserveRoomReqDTO room: dto.getRooms()){
            HashMap<ContextEnums, Object> context = new HashMap<>();
            context.put(ContextEnums.roomId,room.getRoomId());
            context.put(ContextEnums.checkInDate,room.getCheckInDate());
            context.put(ContextEnums.checkOutDate,room.getCheckOutDate());
            IStep step1= stepMap.get(BookingStepEnum.CheckAvailabilityAndReserveStep);
            boolean isReserved=step1.execute(context);
            if(!isReserved){
                throw new InvalidBookingException("Room with id: "+room.getRoomId()+" is already booked between "+room.getCheckInDate()+" and "+room.getCheckOutDate());
            }
        }
        log.info("rooms reserved");
        // step 2
        HashMap<UUID,PriceDTO> priceMap=new HashMap<>();
        double totalAccommodationCost=0;
        int totalNumberOfRooms=0;
        double totalGstAmount=0.0;
        for(ReserveRoomReqDTO roomReqDTO : dto.getRooms()){
            RoomResDTO room=requestedRooms.get(roomReqDTO.getRoomId());
            long totalNights= ChronoUnit.DAYS.between(roomReqDTO.getCheckInDate(),roomReqDTO.getCheckOutDate());
            PriceDTO priceBreakdown=priceService.makePriceDTO(roomReqDTO.getRoomId(),
                    room.getRoomType(),
                    roomReqDTO.getNoOfRooms(),
                    room.getPricePerNight(),
                    totalNights);
            totalAccommodationCost+=priceBreakdown.getAccommodationCost();
            totalGstAmount+=priceBreakdown.getGstAmount();
            totalNumberOfRooms+=roomReqDTO.getNoOfRooms();
            priceMap.put(roomReqDTO.getRoomId(),priceBreakdown);
        }
        double totalPayableAmount= priceUtil.calculateTotalPayableAmount(totalAccommodationCost,totalGstAmount);
        double convenienceFee= priceUtil.getConvenienceFee();
        log.info("price calculated");
        HashMap<ContextEnums,Object> context=new HashMap<>();
        CreateBookingContextDTO contextDTO=contextMapper.toCreateBookingContextDTO(dto,totalNumberOfRooms,totalPayableAmount, convenienceFee,guestId);
        context.put(ContextEnums.createBookingContextDTO,contextDTO);
        IStep step2=stepMap.get(BookingStepEnum.CreateBooking);
        step2.execute(context);
        log.info("booking created");
        // step 3
        UUID bookingId=(UUID) context.get(ContextEnums.bookingId);
        List<CreateBookingRoomContextDTO> rooms=getBookingRoomContextDTO(dto.getRooms(),priceMap,requestedRooms,property,bookingId);
        context.put(ContextEnums.createBookingRoomContextDTO,rooms);
        context.put(ContextEnums.bookingId,bookingId);
        IStep step3=stepMap.get(BookingStepEnum.CreateBookingRoomStep);
        step3.execute(context);
        log.info("room added to booking");
        addToRedis(bookingId,guestId);
        return bookingResMapper.reserveResDTO(dto,priceMap,totalPayableAmount,
                bookingId,requestedRooms,dto.getRooms(), PriceUtil.convenienceFee);
    }



    // it is canceling the booking with reserved status
    @Override
    @Transactional
    public String cancelBookingReservation(UUID bookingId){
        HashMap<ContextEnums, Object> map=new HashMap<>();
        map.put(ContextEnums.bookingId,bookingId);
        IStep step=stepMap.get(BookingStepEnum.CancelBookingReservation);
        boolean result=step.execute(map);
        if(!result){
            return "Booking is not in reserved state, so can't cancel reservation";
        }
        return "Booking reservation cancelled successfully";
    }

    private List<CreateBookingRoomContextDTO>  getBookingRoomContextDTO(List<ReserveRoomReqDTO> roomReqDTOS, HashMap<UUID,PriceDTO> priceMap,HashMap<UUID,RoomResDTO> roomMap,PropertyResDTO property,UUID bookingId){
        List<CreateBookingRoomContextDTO> rooms=new ArrayList<>();
        for(ReserveRoomReqDTO roomReqDTO : roomReqDTOS){
            RoomResDTO room=roomMap.get(roomReqDTO.getRoomId());
            PriceDTO priceDTO=priceMap.get(roomReqDTO.getRoomId());
            CreateBookingRoomContextDTO dto1=contextMapper.toCreateBookingRoomContextDTO(roomReqDTO,bookingId, room,property,
                    priceDTO.getGstPercentage());
            rooms.add(dto1);
        }
        return rooms;
    }

    private void addToRedis(UUID bookingId,UUID guestId){
        publishToRedis.publishToRedis(bookingId,guestId);
    }

}