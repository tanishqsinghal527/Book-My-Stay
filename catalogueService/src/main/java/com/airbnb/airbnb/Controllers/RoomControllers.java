package com.airbnb.airbnb.Controllers;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.HostDTO.HostRoomDetailedDashboardResDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.*;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedRoomDTO;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IActiveStatusService;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
import com.airbnb.airbnb.Services.Final.RoomService.IRoomAddService;
import com.airbnb.airbnb.Services.Final.RoomService.IRoomModifyService;
import com.airbnb.airbnb.Services.Final.RoomService.IRoomReadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalogue")
@RequiredArgsConstructor
@Slf4j
public class RoomControllers {

    private final IRoomAddService roomAddService;
    private final IRoomModifyService roomModifyService;
    private final IRoomReadService roomReadService;
    private final IVerificationService verificationService;
    private final IActiveStatusService activeStatusService;


    @PostMapping("/properties/{propertyId}/rooms")
    public ResponseEntity<AddRoomResDTO> addNewRoom(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId, @Valid @RequestBody AddRoomTypeReqDTO dto){
        AddRoomResDTO res= roomAddService.addNewRoom(hostId,propertyId,dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/properties/{propertyId}/rooms/{roomId}/basic-details")
    public ResponseEntity<String> addRoomBasicDetails(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomBasicDetailsReqDTO dto){
        String res= roomAddService.addRoomBasicDetails(hostId,propertyId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PostMapping("/properties/{propertyId}/rooms/{roomId}/accommodations")
    public ResponseEntity<String> addRoomAccommodationDetails(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomAccommodationDetailsReqDTO dto){
        String res= roomAddService.addRoomAccommodationDetails(hostId,propertyId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);

    }

    @PostMapping("/properties/{propertyId}/rooms/{roomId}/amenities")
    public ResponseEntity<String> addRoomAmenities(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@PathVariable UUID roomId,@Valid @RequestBody AddAmenitiesReqDTO dto){
        String res= roomAddService.addRoomAmenities(hostId,propertyId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PostMapping("/properties/{propertyId}/rooms/{roomId}/images")
    public ResponseEntity<String> addRoomImages(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomImagesReqDTO dto){
        String res= roomAddService.addRoomImages(hostId,propertyId,roomId,dto);
        log.info("res {}",res);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PostMapping("/properties/{propertyId}/rooms/{roomId}/prices")
    public ResponseEntity<String> addRoomPrices(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomPriceReqDTO dto){
        String res= roomAddService.addRoomPrices(hostId,propertyId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/type")
    public ResponseEntity<String> modifyRoomType(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomTypeReqDTO dto){
        String res= roomModifyService.modifyRoomType(hostId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/basic-details")
    public ResponseEntity<String> modifyRoomBasicDetails(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomBasicDetailsReqDTO dto){
        String res=  roomModifyService.modifyRoomBasicDetails(hostId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/accommodations")
    public ResponseEntity<String> modifyRoomAccommodationDetails(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomAccommodationDetailsReqDTO dto){
        String  res=  roomModifyService.modifyRoomAccommodationDetails(hostId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/amenities")
    public ResponseEntity<String> modifyRoomAmenities(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@Valid @RequestBody AddAmenitiesReqDTO dto){
        String res=  roomModifyService.modifyRoomAmenities(hostId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/images")
    public ResponseEntity<String> modifyRoomImages(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomImagesReqDTO dto){
        String res=roomModifyService.modifyRoomImages(hostId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/prices")
    public ResponseEntity<String> modifyRoomPrices(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@Valid @RequestBody AddRoomPriceReqDTO dto){
        String res=roomModifyService.modifyRoomPrices(hostId,roomId,dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    // check these api
    @DeleteMapping("/room-registrations/{registrationId}")
    public ResponseEntity<String> cancelRoomRegistration(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID registrationId){
        String res=  roomModifyService.cancelRoomRegistration(hostId,registrationId);
        return ResponseEntity.status(HttpStatus.OK).body(res);

    }

    @DeleteMapping("/rooms/{roomId}")
    public ResponseEntity<String> deleteRoomById(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId){
        String res=roomModifyService.deleteRoomById(hostId,roomId);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/verification-status")
    public ResponseEntity<String> changeRoomVerificationStatus(@PathVariable UUID roomId,@RequestParam VerificationStatusEnums verificationStatus){
        String res= verificationService.changeRoomVerificationStatus(roomId,verificationStatus);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @PatchMapping("/rooms/{roomId}/active-status")
    public ResponseEntity<String> changeRoomActiveStatusByRoomId(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId,@RequestParam ActiveStatusEnums status){
        String res= activeStatusService.changeRoomActiveStatusByRoomId(hostId,roomId,status);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    // check these get apis tooo
    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<?> getRoomDetailsByIdHostDTO(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID roomId){
        HostRoomDetailedDashboardResDTO res= roomReadService.getRoomDetailsByIdHostDTO(hostId,roomId);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }


    // User API
    @GetMapping("/public/rooms/{roomId}")
    public UserDetailedRoomDTO getRoomDetailsByIdUserDTO(@PathVariable UUID roomId){
        return roomReadService.getRoomDetailsByIdUserDTO(roomId);
    }
}
