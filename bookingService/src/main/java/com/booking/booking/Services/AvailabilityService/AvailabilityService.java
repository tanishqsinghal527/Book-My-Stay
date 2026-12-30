package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.DTO.AvailabilityResDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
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
import org.springframework.dao.DataIntegrityViolationException;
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
        List<AvailabilityEntity> availableDates=availabilityRepo.findBookedDates(roomId);
        List<LocalDate> ll=new ArrayList<>();
        for(AvailabilityEntity availability : availableDates){
            ll.add(availability.getDate());
        }
        return AvailabilityResDTO.builder()
                .dates(ll)
                .build();
    }

    private void applyStockChange(RoomAvailabilityEntity entity, int newTotalStock) {
        if (newTotalStock <= 0) {
            throw new InvalidBookingException("Room stock must be positive");
        }
        int oldTotalStock = entity.getTotalNoOfRooms();
        int delta = newTotalStock - oldTotalStock;
        if (delta == 0) {
            return;
        }
        List<AvailabilityEntity> futureRows = availabilityRepo.findFutureByRoomIdForUpdate(entity.getRoomId(), LocalDate.now());
        for (AvailabilityEntity row : futureRows) {
            int updatedLeft = row.getNoOfRoomsLeft() + delta;
            if (updatedLeft < 0) {
                throw new InvalidBookingException(
                        "Cannot reduce stock for room " + entity.getRoomId() + " to " + newTotalStock
                                + " because existing reservations on " + row.getDate() + " exceed the new stock");
            }
        }
        for (AvailabilityEntity row : futureRows) {
            row.setNoOfRoomsLeft(row.getNoOfRoomsLeft() + delta);
        }
        if (!futureRows.isEmpty()) {
            availabilityRepo.saveAll(futureRows);
        }
        entity.setTotalNoOfRooms(newTotalStock);
    }

    @Override
    @Transactional
    public String changeAvailabilityStatus(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null || dto.getRoomActiveStatus() == null) {
            throw new InvalidBookingException("roomId and roomActiveStatus are required");
        }
        UUID roomId = dto.getRoomId();
        ActiveStatusEnums activeStatus = dto.getRoomActiveStatus();
        log.info("Updating availability for room {} status={} noOfRooms={}", roomId, activeStatus, dto.getNoOfRooms());

        Optional<RoomAvailabilityEntity> optionalEntity = roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
        if (optionalEntity.isEmpty()) {
            if (activeStatus == ActiveStatusEnums.ACTIVE && dto.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED) {
                return addRoomsForAvailability(dto);
            }
            log.info("Room {} not present in inventory; ignoring {} update", roomId, activeStatus);
            return "Room inventory record not found; no changes made";
        }
        RoomAvailabilityEntity entity = optionalEntity.get();
        if (dto.getNoOfRooms() > 0 && dto.getNoOfRooms() != entity.getTotalNoOfRooms()) {
            applyStockChange(entity, dto.getNoOfRooms());
        }
        entity.setActiveStatus(activeStatus);
        roomAvailabilityRepo.save(entity);
        return "availability status changed successfully";
    }

    @Override
    @Transactional
    public String deleteRoomFromAvailability(RoomEventInterserviceDTO dto){
        if (dto == null || dto.getRoomId() == null) {
            throw new InvalidBookingException("roomId is required");
        }
        UUID roomId = dto.getRoomId();
        cancelBooking(roomId);
        availabilityRepo.deleteFutureByRoomId(roomId, LocalDate.now());
        int deleted = roomAvailabilityRepo.deleteByRoomId(roomId);
        if (deleted == 0) {
            log.info("Room {} already deleted from inventory", roomId);
        }
        return "room deleted successfully";
    }

    private void cancelBooking(UUID roomId){
        bookingModifyService.cancelBookingByRoomId(roomId);
    }

    @Override
    @Transactional
    public String addRoomsForAvailability(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null) {
            throw new InvalidBookingException("roomId is required");
        }
        if (dto.getRoomActiveStatus() != ActiveStatusEnums.ACTIVE || dto.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED) {
            throw new InvalidBookingException("room can't be added for booking");
        }
        if (dto.getNoOfRooms() <= 0) {
            throw new InvalidBookingException("Room stock must be positive");
        }

        Optional<RoomAvailabilityEntity> existingOpt = roomAvailabilityRepo.findByRoomIdForUpdate(dto.getRoomId());
        if (existingOpt.isPresent()) {
            RoomAvailabilityEntity existing = existingOpt.get();
            if (dto.getNoOfRooms() != existing.getTotalNoOfRooms()) {
                applyStockChange(existing, dto.getNoOfRooms());
            }
            existing.setActiveStatus(dto.getRoomActiveStatus());
            roomAvailabilityRepo.save(existing);
            return "Room inventory reactivated successfully.";
        }

        RoomAvailabilityEntity entity = RoomAvailabilityEntity.builder()
                .roomId(dto.getRoomId())
                .totalNoOfRooms(dto.getNoOfRooms())
                .activeStatus(dto.getRoomActiveStatus())
                .build();
        try {
            roomAvailabilityRepo.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            RoomAvailabilityEntity concurrent = roomAvailabilityRepo.findByRoomIdForUpdate(dto.getRoomId())
                    .orElseThrow(() -> ex);
            if (dto.getNoOfRooms() != concurrent.getTotalNoOfRooms()) {
                applyStockChange(concurrent, dto.getNoOfRooms());
            }
            concurrent.setActiveStatus(dto.getRoomActiveStatus());
            roomAvailabilityRepo.save(concurrent);
            return "Room inventory already registered; reactivated successfully.";
        }
        return "Room registered successfully. Availability calendar will be generated within the next 24 hours. " +
                "After that, guests can start booking it.";
    }
}
