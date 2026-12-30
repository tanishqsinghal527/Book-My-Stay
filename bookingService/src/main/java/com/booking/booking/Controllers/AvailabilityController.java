package com.booking.booking.Controllers;

import com.booking.booking.DTO.AvailabilityResDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Services.AvailabilityService.IAvailabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class AvailabilityController {

    private final IAvailabilityService availabilityService;
// in all these api we dont need any user auth as all these are public apis
    @GetMapping("/availability/room/{roomId}/available-dates")
    public AvailabilityResDTO getAvailableDates(@PathVariable UUID roomId){
        return availabilityService.getAvailableDates(roomId);
    }

    @GetMapping("/availability/room/{roomId}/unavailable-dates")
    public AvailabilityResDTO getUnavailableDates(@PathVariable UUID roomId){
        return availabilityService.getUnavailableDates(roomId);
    }

    // inter service communication api
    @PostMapping("/internal/availability/rooms")
    public String addRoomsForAvailability(@RequestBody RoomEventInterserviceDTO dto){
        return  availabilityService.addRoomsForAvailability(dto);
    }

    // inter service communication api
    @PatchMapping("/internal/availability/rooms/status")
    public String changeAvailabilityStatus(@RequestBody RoomEventInterserviceDTO dto){
        return availabilityService.changeAvailabilityStatus(dto);
    }

    // inter service communication api
    @DeleteMapping("/internal/availability/rooms/")
    public String deleteRoomFromAvailability(@RequestBody RoomEventInterserviceDTO dto){
        return availabilityService.deleteRoomFromAvailability(dto);
    }
}
