package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisAddressDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisAmenityDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisDetailedRoomDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.*;
import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserMapper implements IUserMapper {

    private UserAddressResDTO toUserAddressResDTO(RedisAddressDTO dto){
        return UserAddressResDTO.builder()
                .address(dto.getAddress())
                .landmark(dto.getLandmark())
                .state(dto.getState())
                .pinCode(dto.getPinCode())
                .longitude(dto.getLongitude())
                .latitude(dto.getLatitude())
                .city(dto.getCity())
                .build();
    }

    private UserRoomDTO toUserRoomDTO(RedisDetailedRoomDTO dto){
        int guest=dto.getMaxAdults()+dto.getMaxChildren();
        return UserRoomDTO.builder()
                .roomId(dto.getRoomId())
                .roomType(dto.getRoomType())
                .guests(guest)
                .noOfBathrooms(dto.getNoOfBathrooms())
                .noOfBedrooms(dto.getNoOfBedrooms())
                .pricePerNight(dto.getPricePerNight())
                .pricePerHour(dto.getPricePerHour())
                .isHourlyStayAvailable(dto.isHourlyStayAvailable())
                .roomThumbnailImageURL(dto.getRoomThumbnailImage())
                .roomVerificationStatus(dto.getRoomVerificationStatus())
                .activeStatusEnums(dto.getActiveStatusEnums())
                .build();
    }

    @Override
    public UserDetailedRoomDTO toUserDetailedRoomDTO(RedisDetailedRoomDTO dto){
        List<String> roomAmenities=new ArrayList<>();
        for(RedisAmenityDTO amenityDTO : dto.getRoomAmenities()){
            roomAmenities.add(amenityDTO.getAmenityName());
        }
        return UserDetailedRoomDTO.builder()
                .roomId(dto.getRoomId())
                .roomType(dto.getRoomType())
                .maxAdults(dto.getMaxAdults())
                .maxChildren(dto.getMaxChildren())
                .maxInfants(dto.getMaxInfants())
                .noOfBathrooms(dto.getNoOfBathrooms())
                .noOfBedrooms(dto.getNoOfBedrooms())
                .roomDescription(dto.getRoomDescription())
                .pricePerNight(dto.getPricePerNight())
                .pricePerHour(dto.getPricePerHour())
                .isHourlyStayAvailable(dto.isHourlyStayAvailable())
                .roomImagesURL(dto.getRoomImagesURL())
                .roomVerificationStatus(dto.getRoomVerificationStatus())
                .roomAmenities(roomAmenities)
                .activeStatusEnums(dto.getActiveStatusEnums())
                .build();
    }

    @Override
    public UserPropertyDTO toUserPropertyDTO(RedisPropertyDetailedDTO dto){
        double pricePerNight=Double.MAX_VALUE;
        double pricePerHour=Double.MAX_VALUE;
        for(RedisDetailedRoomDTO room:dto.getRooms()){
            pricePerHour=Math.min(pricePerHour,room.getPricePerHour());
            pricePerNight=Math.min(pricePerNight,room.getPricePerNight());
        }
        if(pricePerHour==Double.MAX_VALUE){
            pricePerHour=0.0;
        }
        if(pricePerNight==Double.MAX_VALUE){
            pricePerNight=0.0;
        }
        String state=null;
        String city=null;
        if(dto.getAddress()!=null){
            state=dto.getAddress().getState();
            city=dto.getAddress().getCity();
        }
        return UserPropertyDTO.builder()
                .propertyId(dto.getPropertyId())
                .propertyType(dto.getPropertyType())
                .propertyName(dto.getPropertyName())
                .propertyVerificationStatus(dto.getPropertyVerificationStatus())
                .thumbnailImageURL(dto.getPropertyThumbnailImageURL())
                .avgRating(dto.getAvgRating())
                .state(state)
                .city(city)
                .pricePerNight(pricePerNight)
                .pricePerHour(pricePerHour)
                .propertyStatus(dto.getPropertyStatus())
                .build();
    }

    @Override
    public UserDetailedPropertyDTO toUserDetailedPropertyDTO(RedisPropertyDetailedDTO dto,String hostName){
        List<String> propertyAmenities=new ArrayList<>();
        for(RedisAmenityDTO amenityDTO : dto.getPropertyAmenities()){
            propertyAmenities.add(amenityDTO.getAmenityName());
        }
        List<UserRoomDTO> rooms=new ArrayList<>();
        for(RedisDetailedRoomDTO room : dto.getRooms()){
            if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE) {
                rooms.add(toUserRoomDTO(room));
            }
        }
        UserAddressResDTO address=toUserAddressResDTO(dto.getAddress());
        return UserDetailedPropertyDTO.builder()
                .propertyId(dto.getPropertyId())
                .hostName(hostName)
                .propertyType(dto.getPropertyType())
                .propertyName(dto.getPropertyName())
                .propertyDescription(dto.getPropertyDescription())
                .checkInTime(dto.getCheckInTime())
                .checkOutTime(dto.getCheckOutTime())
                .propertyVerificationStatus(dto.getPropertyVerificationStatus())
                .propertyImagesURL(dto.getPropertyImagesURL())
                .avgRating(dto.getAvgRating())
                .propertyAmenities(propertyAmenities)
                .rooms(rooms)
                .address(address)
                .propertyStatus(dto.getPropertyStatus())
                .build();
    }

    //------------------------
    //   Map from Entities
    //-----------------------
    private UserRoomDTO toUserRoomDTO(RoomEntity room){
        int guest=room.getMaxAdults()+room.getMaxChildren();
        return UserRoomDTO.builder()
                .roomId(room.getId())
                .roomType(room.getRoomType())
                .guests(guest)
                .noOfBathrooms(room.getNoOfBathrooms())
                .noOfBedrooms(room.getNoOfBedrooms())
                .pricePerNight(room.getPricePerNight())
                .pricePerHour(room.getPricePerHour())
                .isHourlyStayAvailable(room.isHourlyStayAvailable())
                .roomThumbnailImageURL(room.getRoomThumbnailImageURL())
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .activeStatusEnums(room.getActiveStatusEnums())
                .build();
    }

    private UserAddressResDTO toUserAddressResDTO(AddressEntity address){
        return UserAddressResDTO.builder()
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
    public UserPropertyDTO toUserPropertyDTO(PropertyEntity property){
        double pricePerNight=Double.MAX_VALUE;
        double pricePerHour=Double.MAX_VALUE;
        for(RoomEntity room:property.getRooms()){
            if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE) {
                pricePerHour = Math.min(pricePerHour, room.getPricePerHour());
                pricePerNight = Math.min(pricePerNight, room.getPricePerNight());
            }
        }
        if(pricePerHour==Double.MAX_VALUE){
            pricePerHour=0.0;
        }
        if(pricePerNight==Double.MAX_VALUE){
            pricePerNight=0.0;
        }
        String state=null;
        String city=null;
        if(property.getAddress()!=null){
            state=property.getAddress().getState();
            city=property.getAddress().getCity();
        }
        return UserPropertyDTO.builder()
                .propertyId(property.getId())
                .propertyType(property.getPropertyType())
                .propertyName(property.getPropertyName())
                .propertyVerificationStatus(property.getPropertyVerificationStatus())
                .thumbnailImageURL(property.getThumbnailImageURL())
                .avgRating(property.getAvgRating())
                .state(state)
                .city(city)
                .pricePerNight(pricePerNight)
                .pricePerHour(pricePerHour)
                .propertyStatus(property.getPropertyStatus())
                .build();
    }

    @Override
    public UserDetailedPropertyDTO toUserDetailedPropertyDTO(PropertyEntity property, String hostName){
        List<String> propertyAmenities=new ArrayList<>();
        for(PropertyAmenitiesEntity amenity : property.getPropertyAmenities()){
            propertyAmenities.add(amenity.getAmenity().getAmenityName());
        }
        List<UserRoomDTO> rooms=new ArrayList<>();
        for(RoomEntity room : property.getRooms()){
            if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE) {
                rooms.add(toUserRoomDTO(room));
            }
        }
        UserAddressResDTO address=toUserAddressResDTO(property.getAddress());
        List<String> imagesUrl=new ArrayList<>();
        for(PropertyImageEntity image:  property.getPropertyImagesURL()){
            imagesUrl.add(image.getPropertyImageUrl());
        }
        return UserDetailedPropertyDTO.builder()
                .propertyId(property.getId())
                .hostName(hostName)
                .propertyType(property.getPropertyType())
                .propertyName(property.getPropertyName())
                .propertyDescription(property.getPropertyDescription())
                .checkInTime(property.getCheckInTime())
                .checkOutTime(property.getCheckOutTime())
                .propertyVerificationStatus(property.getPropertyVerificationStatus())
                .propertyImagesURL(imagesUrl)
                .avgRating(property.getAvgRating())
                .propertyAmenities(propertyAmenities)
                .rooms(rooms)
                .address(address)
                .propertyStatus(property.getPropertyStatus())
                .build();
    }

    @Override
    public UserDetailedRoomDTO toUserDetailedRoomDTO(RoomEntity room){
        List<String> roomAmenities=new ArrayList<>();
        for(RoomAmenitiesEntity amenity : room.getRoomAmenities()){
            roomAmenities.add(amenity.getAmenity().getAmenityName());
        }
        List<String> imagesUrl=new ArrayList<>();
        for(RoomImageEntity image :room.getRoomImagesURL()){
            imagesUrl.add(image.getRoomImageUrl());
        }
        return UserDetailedRoomDTO.builder()
                .roomId(room.getId())
                .roomType(room.getRoomType())
                .maxAdults(room.getMaxAdults())
                .maxChildren(room.getMaxChildren())
                .maxInfants(room.getMaxInfants())
                .noOfBathrooms(room.getNoOfBathrooms())
                .noOfBedrooms(room.getNoOfBedrooms())
                .roomDescription(room.getRoomDescription())
                .pricePerNight(room.getPricePerNight())
                .pricePerHour(room.getPricePerHour())
                .isHourlyStayAvailable(room.isHourlyStayAvailable())
                .roomImagesURL(imagesUrl)
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .roomAmenities(roomAmenities)
                .build();
    }
}
