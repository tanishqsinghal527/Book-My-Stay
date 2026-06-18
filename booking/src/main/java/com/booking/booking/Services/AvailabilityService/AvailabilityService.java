package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.DTO.AvailabilityResDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Entities.AvailabilityEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Repositories.AvailabilityRepo;
import com.booking.booking.Repositories.RoomAvailabilityRepo;
import com.booking.booking.Services.BookingService.IBookingModifyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvailabilityService implements IAvailabilityService {

    private final AvailabilityRepo availabilityRepo;
    private final RoomAvailabilityRepo roomAvailabilityRepo;
    private final IBookingModifyService bookingModifyService;


    @Scheduled(cron = "0 47 5 * * *")
    @Transactional
    public void addAvailability(){
        log.info("Adding Availability for rooms");
        availabilityRepo.updateAvailability(LocalDate.now().plusDays(10));
        log.info("Availability added successfully");
    }




    @Override
    public AvailabilityResDTO getAvailableDates(UUID roomId){
        RoomAvailabilityEntity roomAvailabilityEntity=roomAvailabilityRepo.findByRoomId(roomId);
        if(roomAvailabilityEntity==null || roomAvailabilityEntity.getActiveStatus()!=ActiveStatusEnums.ACTIVE){
            return AvailabilityResDTO.builder()
                    .dates(Collections.emptyList())
                    .build();
        }
        List<AvailabilityEntity> availableDates=availabilityRepo.findAvailableDates(roomId);
        List<LocalDate> ll=new ArrayList<>();
        for(AvailabilityEntity availability : availableDates){
            ll.add(availability.getDate());
        }
        return AvailabilityResDTO.builder()
                .dates(ll)
                .build();
    }

    @Override
    public AvailabilityResDTO getUnavailableDates(UUID roomId){
        // if room doesn't exist it will return empty list
        List<AvailabilityEntity> availableDates=availabilityRepo.findBookedDates(roomId);
        List<LocalDate> ll=new ArrayList<>();
        for(AvailabilityEntity availability : availableDates){
            ll.add(availability.getDate());
        }
        return AvailabilityResDTO.builder()
                .dates(ll)
                .build();
    }

    @Override
    @Transactional
    public String changeAvailabilityStatus(RoomEventInterserviceDTO dto) {
        UUID roomId=dto.getRoomId();
        ActiveStatusEnums activeStatus=dto.getRoomActiveStatus();
        log.info("req came for room : {} and status {} ",roomId,activeStatus);
        roomAvailabilityRepo.updateActiveStatusByRoomId(roomId,activeStatus.toString());
        return "availability status changed successfully";
    }

    @Override
    public String deleteRoomFromAvailability(RoomEventInterserviceDTO dto){
        UUID roomId=dto.getRoomId();
        cancelBooking(roomId);
        roomAvailabilityRepo.deleteById(roomId);
        return "room deleted successfully";
    }

    private void cancelBooking(UUID roomId){
        bookingModifyService.cancelBookingByRoomId(roomId);
    }

    @Override
    public String addRoomsForAvailability(RoomEventInterserviceDTO dto) {
        if(dto.getRoomActiveStatus()!= ActiveStatusEnums.ACTIVE || dto.getRoomVerificationStatus()!= VerificationStatusEnums.VERIFIED){
            throw new InvalidBookingException("room can't be added for booking");
        }
        RoomAvailabilityEntity entity=RoomAvailabilityEntity.builder()
                .roomId(dto.getRoomId())
                .totalNoOfRooms(dto.getNoOfRooms())
                .activeStatus(dto.getRoomActiveStatus())
                .build();
        roomAvailabilityRepo.save(entity);
        return "Room registered successfully. Availability calendar will be generated within the next 24 hours. " +
                "After that, guests can start booking it.";
    }
}
