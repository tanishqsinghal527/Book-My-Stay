package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisAddressDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisAmenityDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisDetailedRoomDTO;
import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RedisMapper implements IRedisMapper {

    private RedisAddressDTO toRedisAddressDTO(AddressEntity address){
        if(address==null){
            return null;
        }
        return RedisAddressDTO.builder()
                .address(address.getAddress())
                .landmark(address.getLandmark())
                .state(address.getState())
                .pinCode(address.getPinCode())
                .longitude(address.getLongitude())
                .latitude(address.getLatitude())
                .city(address.getCity())
                .build();
    }

    private RedisAmenityDTO toRedisRoomAmenityDTO(RoomAmenitiesEntity amenity){
        if(amenity==null){
            return null;
        }
        return  RedisAmenityDTO.builder()
                .amenityId(amenity.getAmenity().getId())
                .amenityName(amenity.getAmenity().getAmenityName())
                .build();
    }

    private RedisAmenityDTO toRedisPropertyAmenityDTO(PropertyAmenitiesEntity amenity){
        if(amenity==null){
            return null;
        }
        return  RedisAmenityDTO.builder()
                .amenityId(amenity.getAmenity().getId())
                .amenityName(amenity.getAmenity().getAmenityName())
                .build();
    }
    public RedisDetailedRoomDTO toRedisDetailedRoomDTO(RoomEntity room){
        List<RedisAmenityDTO> roomAmenities=new ArrayList<>();
        for(RoomAmenitiesEntity amenity:room.getRoomAmenities()){
            roomAmenities.add(toRedisRoomAmenityDTO(amenity));
        }
        List<String> imagesUrl=new ArrayList<>();
        for(RoomImageEntity image :room.getRoomImagesURL()){
            imagesUrl.add(image.getRoomImageUrl());
        }
        return RedisDetailedRoomDTO.builder()
                .roomId(room.getId())
                .roomType(room.getRoomType())
                .maxAdults(room.getMaxAdults())
                .maxChildren(room.getMaxChildren())
                .maxInfants(room.getMaxInfants())
                .noOfBedrooms(room.getNoOfBedrooms())
                .noOfBathrooms(room.getNoOfBathrooms())
                .roomDescription(room.getRoomDescription())
                .noOfRooms(room.getNoOfRooms())
                .pricePerNight(room.getPricePerNight())
                .roomThumbnailImage(room.getRoomThumbnailImageURL())
                .roomImagesURL(imagesUrl)
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .roomAmenities(roomAmenities)
                .activeStatusEnums(room.getActiveStatusEnums())
                .build();
    }
    @Override
    public RedisPropertyDetailedDTO toRedisPropertyDetailedDTO(PropertyEntity property){
        RedisAddressDTO address=toRedisAddressDTO(property.getAddress());
        List<RedisAmenityDTO> propertyAmenities=new ArrayList<>();
        for(PropertyAmenitiesEntity amenity:property.getPropertyAmenities()){
            propertyAmenities.add(toRedisPropertyAmenityDTO(amenity));
        }
        List<RedisDetailedRoomDTO> rooms=new ArrayList<>();
        for(RoomEntity room:property.getRooms()){
            if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED
                    && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE
                    && room.getPricePerNight() > 0) {
                rooms.add(toRedisDetailedRoomDTO(room));
            }
        }
        List<String> imagesUrl=new ArrayList<>();
        for(PropertyImageEntity image:  property.getPropertyImagesURL()){
            imagesUrl.add(image.getPropertyImageUrl());
        }
        return RedisPropertyDetailedDTO.builder()
                .propertyId(property.getId())
                .hostId(property.getHostId())
                .dataVersion(property.getDataVersion() != null ? property.getDataVersion() : 0L)
                .propertyType(property.getPropertyType())
                .propertyName(property.getPropertyName())
                .licenceNum(property.getLicenceNum())
                .licenceExpiryDate(property.getLicenceExpiryDate())
                .propertyDescription(property.getPropertyDescription())
                .checkInTime(property.getCheckInTime())
                .checkOutTime(property.getCheckOutTime())
                .propertyVerificationStatus(property.getPropertyVerificationStatus())
                .propertyImagesURL(imagesUrl)
                .propertyThumbnailImageURL(property.getThumbnailImageURL())
                .licenceImageUrl(property.getLicenceImageUrl())
                .avgRating(property.getAvgRating())
                .propertyStatus(property.getPropertyStatus())
                .propertyAmenities(propertyAmenities)
                .rooms(rooms)
                .address(address)
                .build();
    }
}
