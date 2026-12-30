package com.airbnb.airbnb.Controllers;


import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterservicePropertyDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyBasicDetailsReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyImagesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyTypeReqDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.SearchPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserPropertyDTO;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IActiveStatusService;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
import com.airbnb.airbnb.Services.Final.PropertyService.IAddPropertyService;
import com.airbnb.airbnb.Services.Final.PropertyService.IPropertyModifyService;
import com.airbnb.airbnb.Services.Final.PropertyService.IPropertyReadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalogue")
@RequiredArgsConstructor
@Slf4j
public class PropertyController {
    private final IAddPropertyService propertyAddService;
    private final IPropertyModifyService propertyModifyService;
    private final IPropertyReadService propertyReadService;
    private final IVerificationService verificationService;
    private final IActiveStatusService activeStatusService;

    // ADD PROPERTY
    @PostMapping("/properties")
    public ResponseEntity<?> addNewProperty(@RequestHeader("x-user-id") UUID hostId, @Valid @RequestBody AddPropertyTypeReqDTO dto){
        return ResponseEntity.ok().body(propertyAddService.addNewProperty(hostId,dto));
    }

    @PostMapping("/properties/{propertyId}/basic-details")
    public ResponseEntity<?> addPropertyBasicDetails(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddPropertyBasicDetailsReqDTO dto){

        return ResponseEntity.ok().body(propertyAddService.addPropertyBasicDetails(hostId,propertyId,dto));
    }

    @PostMapping("/properties/{propertyId}/address")
    public ResponseEntity<?> addAddress(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddAddressReqDTO dto){
        return ResponseEntity.ok().body(propertyAddService.addAddress(hostId,propertyId,dto));
    }

    @PostMapping("/properties/{propertyId}/amenities")
    public ResponseEntity<?> addPropertyAmenities(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddAmenitiesReqDTO dto){
        return ResponseEntity.ok().body(propertyAddService.addPropertyAmenities(hostId,propertyId,dto));
    }

    @PostMapping("/properties/{propertyId}/images")
    public ResponseEntity<?> addPropertyImages(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddPropertyImagesReqDTO dto){
        return ResponseEntity.ok().body(propertyAddService.addPropertyImages(hostId,propertyId,dto));
    }

//    MODIFY PROPERTY
    @PatchMapping("/properties/{propertyId}/type")
    public ResponseEntity<?> modifyPropertyType(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddPropertyTypeReqDTO dto){
        return ResponseEntity.ok().body(propertyModifyService.modifyPropertyType(hostId,propertyId,dto));
    }

    @PatchMapping("/properties/{propertyId}/basic-details")
    public ResponseEntity<?> modifyPropertyBasicDetails(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddPropertyBasicDetailsReqDTO dto){
        return ResponseEntity.ok().body(propertyModifyService.modifyPropertyBasicDetails(hostId,propertyId,dto));

    }

    @PatchMapping("/properties/{propertyId}/address")
    public ResponseEntity<?> modifyPropertyAddress(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddAddressReqDTO dto){
        return ResponseEntity.ok().body(propertyModifyService.modifyPropertyAddress(hostId,propertyId,dto));
    }

    @PatchMapping("/properties/{propertyId}/amenities")
    public ResponseEntity<?> modifyPropertyAmenities(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddAmenitiesReqDTO dto){
        return ResponseEntity.ok().body(propertyModifyService.modifyPropertyAmenities(hostId,propertyId,dto));

    }

    @PatchMapping("/properties/{propertyId}/images")
    public ResponseEntity<?> modifyPropertyImages(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId,@Valid @RequestBody AddPropertyImagesReqDTO dto){
        return ResponseEntity.ok().body(propertyModifyService.modifyPropertyImages(hostId,propertyId,dto));

    }

    // check these 4 methods
    @PatchMapping("/properties/{propertyId}/status")
    public ResponseEntity<?> updatePropertyStatus(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId, @RequestParam ActiveStatusEnums status){
        return ResponseEntity.ok().body(activeStatusService.updatePropertyStatus(hostId,propertyId,status));
    }

    @PatchMapping("/properties/{propertyId}/verification-status")
    public ResponseEntity<?> changePropertyVerificationStatus(@PathVariable UUID propertyId, @RequestParam VerificationStatusEnums status){
        verificationService.changePropertyVerificationStatus(propertyId,status);
        return  ResponseEntity.status(HttpStatus.OK).body("verification changed successfully");
    }

    @DeleteMapping("/properties/registration/{registrationId}")
    public ResponseEntity<?> cancelPropertyRegistration(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID registrationId){
        return  ResponseEntity.ok().body(propertyModifyService.cancelPropertyRegistration(hostId,registrationId));
    }
    @DeleteMapping("/properties/{propertyId}")
    public ResponseEntity<?> deletePropertyById(@RequestHeader("x-user-id") UUID hostId,@PathVariable UUID propertyId){
        return  ResponseEntity.ok().body(propertyModifyService.deletePropertyById(hostId,propertyId));
    }


    // GET PROPERTY
    @GetMapping("/properties")
    public ResponseEntity<?> getPropertiesByHostId(@RequestHeader("x-user-id") UUID hostId){
        return  ResponseEntity.ok().body(propertyReadService.getPropertiesByHostId(hostId));
    }

    @GetMapping("/properties/{propertyId}")
    public ResponseEntity<?> getHostPropertyDetailsById(@RequestHeader("x-user-id") UUID hostId,@PathVariable  UUID propertyId){
        return  ResponseEntity.ok().body(propertyReadService.getPropertyDetailsById(hostId,propertyId));
    }

    // ----------------
    //    User API's
    //  ---------------
    @GetMapping("/public/properties/feed")
    public List<RedisFeedDTO> getPropertyFeed(){
        return propertyReadService.getPropertyFeed();
    }


    // return property only if property is verified
    @GetMapping("/public/properties/{propertyId}")
    public UserDetailedPropertyDTO getUserPropertyDetailsById(@PathVariable UUID propertyId){
        return propertyReadService.getPropertyByIdForUser(propertyId);
    }

    @GetMapping("/public/properties/search")
    public List<UserPropertyDTO> searchProperty(@RequestParam(value = "propertyType",required = false)  PropertyTypeEnums propertyType,
                                                @RequestParam(value = "state",required = false)  String state,
                                                @RequestParam(value = "city",required = false) String city,
                                                @RequestParam(value = "maxPricePerNight",required = false) Double maxPricePerNight,
                                                @RequestParam(value = "searchTerm",required = false) String searchTerm,
                                                @RequestParam(value = "pageNumber",required = false,defaultValue = "0")int pageNumber){
        if (pageNumber < 0) {
            throw new IllegalArgumentException("pageNumber must be greater than or equal to 0");
        }
        if (maxPricePerNight != null && maxPricePerNight <= 0) {
            throw new IllegalArgumentException("maxPricePerNight must be greater than 0");
        }
        SearchPropertyDTO dto=SearchPropertyDTO.builder()
                .propertyType(propertyType)
                .state(state)
                .city(city)
                .maxPricePerNight(maxPricePerNight)
                .searchTerm(searchTerm)
                .pageNumber(pageNumber)
                .build();
        return propertyReadService.searchProperty(dto);
    }

    @GetMapping("/internal/properties/{propertyId}")
    public InterservicePropertyDTO getPropertyByIdForInterserviceCommunication(@PathVariable UUID propertyId){
        return propertyReadService.getPropertyByIdForInterserviceCommunication(propertyId);
    }
}
