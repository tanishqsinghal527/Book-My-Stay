package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.HostDTO.*;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisAddressDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisAmenityDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisDetailedRoomDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
public class HostMapper implements IHostMapper {

    @Override
    public HostPropertyDashboardResDTO toHostPropertyDashboardResDTO(PropertyEntity property, RegistrationStatusEnums propertyRegistrationStatus){
        String state=null;
        if(property.getAddress()!=null){
            state=property.getAddress().getState();
        }
        return HostPropertyDashboardResDTO.builder()
                .propertyId(property.getId())
                .propertyName(property.getPropertyName())
                .propertyDescription(property.getPropertyDescription())
                .propertyType(property.getPropertyType())
                .licenceNum(property.getLicenceNum())
                .propertyVerificationStatus(property.getPropertyVerificationStatus())
                .thumbnailImageURL(property.getThumbnailImageURL())
                .avgRating(property.getAvgRating())
                .state(state)
                .propertyStatus(property.getPropertyStatus())
                .propertyRegistrationStatus(propertyRegistrationStatus)
                .build();
    }
    private HostAmenityResDTO toHostPropertyAmenityResDTO(PropertyAmenitiesEntity amenity){
        UUID amenityId=null;
        String amenityName=null;
        if(amenity.getAmenity()!=null){
            amenityId=amenity.getAmenity().getId();
            amenityName=amenity.getAmenity().getAmenityName();
        }
        return HostAmenityResDTO.builder()
                            .amenityId(amenityId)
                            .amenityName(amenityName)
                    .build();

    }
    private HostRoomDashboardResDTO toHostRoomDashboardResDTO(RoomEntity room,RegistrationStatusEnums roomRegistrationStatus){
        return  HostRoomDashboardResDTO.builder()
                .roomId(room.getId())
                .roomThumbnailImage(room.getRoomThumbnailImageURL())
                .roomType(room.getRoomType())
                .roomDescription(room.getRoomDescription())
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .pricePerNight(room.getPricePerNight())
                .roomRegistrationStatus(roomRegistrationStatus)
                .activeStatusEnums(room.getActiveStatusEnums())
                .build();
    }
    private HostPropertyAddressResDTO toHostPropertyAddressResDTO(AddressEntity address){
        if(address==null){
            return null;
        }
        return HostPropertyAddressResDTO.builder()
                .address(address.getAddress())
                .landmark(address.getLandmark())
                .state(address.getState())
                .pinCode(address.getPinCode())
                .longitude(address.getLongitude())
                .latitude(address.getLatitude())
                .city(address.getCity())
                .build();
    }

    @Override
    public HostPropertyDetailedDashboardResDTO toHostPropertyDetailedDashboardResDTO(PropertyEntity property, HashMap<UUID,RegistrationStatusEnums> roomRegistrationStatus){
         List<HostAmenityResDTO> hostAmenityResDTOS=new ArrayList<>();
         for(PropertyAmenitiesEntity amenity:property.getPropertyAmenities()) {
             hostAmenityResDTOS.add(toHostPropertyAmenityResDTO(amenity));
         }
         List<HostRoomDashboardResDTO> hostRoomDashboardResDTO=new ArrayList<>();
         for(RoomEntity room:property.getRooms()){
             hostRoomDashboardResDTO.add(toHostRoomDashboardResDTO(room,roomRegistrationStatus.get(room.getId())));
         }
         List<String> imagesUrl=new ArrayList<>();
         for(PropertyImageEntity image:  property.getPropertyImagesURL()){
             imagesUrl.add(image.getPropertyImageUrl());
        }
         HostPropertyAddressResDTO hostPropertyAddressResDTO=toHostPropertyAddressResDTO(property.getAddress());
         return HostPropertyDetailedDashboardResDTO.builder()
                 .propertyId(property.getId())
                 .propertyType(property.getPropertyType())
                 .propertyName(property.getPropertyName())
                 .licenceNum(property.getLicenceNum())
                 .licenceExpiryDate(property.getLicenceExpiryDate())
                 .propertyDescription(property.getPropertyDescription())
                 .checkInTime(property.getCheckInTime())
                 .checkOutTime(property.getCheckOutTime())
                 .propertyVerificationStatus(property.getPropertyVerificationStatus())
                 .propertyImagesURL(imagesUrl)
                 .thumbnailImageURL(property.getThumbnailImageURL())
                 .licenceImageUrl(property.getLicenceImageUrl())
                 .avgRating(property.getAvgRating())
                 .propertyStatus(property.getPropertyStatus())
                 .propertyAmenities(hostAmenityResDTOS)
                 .rooms(hostRoomDashboardResDTO)
                 .address(hostPropertyAddressResDTO)
            .build();
    }
    private HostAmenityResDTO toHostRoomAmenityResDTO(RoomAmenitiesEntity amenity){
        UUID amenityId=null;
        String amenityName=null;
        if(amenity.getAmenity()!=null){
            amenityId=amenity.getAmenity().getId();
            amenityName=amenity.getAmenity().getAmenityName();
        }
        return HostAmenityResDTO.builder()
                .amenityId(amenityId)
                .amenityName(amenityName)
                .build();

    }
    @Override
    public HostRoomDetailedDashboardResDTO hostRoomDetailedDashboardDTO(RoomEntity room){
        List<HostAmenityResDTO> hostAmenityResDTOS=new ArrayList<>();
        for(RoomAmenitiesEntity amenity: room.getRoomAmenities()){
            hostAmenityResDTOS.add(toHostRoomAmenityResDTO(amenity));
        }
        List<String> imagesUrl=new ArrayList<>();
        for(RoomImageEntity image :room.getRoomImagesURL()){
            imagesUrl.add(image.getRoomImageUrl());
        }
        return HostRoomDetailedDashboardResDTO.builder()
                .roomId(room.getId())
                .roomType(room.getRoomType())
                .maxAdults(room.getMaxAdults())
                .maxChildren(room.getMaxChildren())
                .maxInfants(room.getMaxInfants())
                .noOfBedrooms(room.getNoOfBedrooms())
                .noOfBathrooms(room.getNoOfBathrooms())
                .roomDescription(room.getRoomDescription())
                .noOfRooms(room.getNoOfRooms())
                .confirmedStock(room.getConfirmedStock())
                .requestedStock(room.getRequestedStock())
                .stockSyncStatus(room.getStockSyncStatus())
                .lastStockError(room.getLastStockError())
                .pricePerNight(room.getPricePerNight())
                .roomThumbnailImage(room.getRoomThumbnailImageURL())
                .roomImagesURL(imagesUrl)
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .roomAmenities(hostAmenityResDTOS)
                .activeStatusEnums(room.getActiveStatusEnums())
                .build();
    }
}
