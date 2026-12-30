package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterserviceAddressDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterserviceAmenityDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterservicePropertyDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterserviceRoomDTO;
import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
public class InterserviceMapper implements IInterserviceRoomMapper {

    @Override
    public InterservicePropertyDTO toInterservicePropertyDTO(PropertyEntity property, HashMap<UUID, RegistrationStatusEnums> map){
        List<InterserviceAmenityDTO> propertyAmenities=toPropertyAmenities(property.getPropertyAmenities());
        InterserviceAddressDTO address=toInterserviceAddressDTO(property.getAddress());
        List<InterserviceRoomDTO> rooms=new ArrayList<>();
        for(RoomEntity room : property.getRooms()){
            RegistrationStatusEnums status=map.get(room.getId());
            if(status==RegistrationStatusEnums.COMPLETED){
               InterserviceRoomDTO dto = toInterserviceRoomDTO(room);
               rooms.add(dto);
            }
        }
        List<String> imagesUrl=new ArrayList<>();
        for(PropertyImageEntity image:  property.getPropertyImagesURL()){
            imagesUrl.add(image.getPropertyImageUrl());
        }
        return InterservicePropertyDTO.builder()
                .propertyId(property.getId())
                .hostId(property.getHostId())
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
                .propertyAmenities(propertyAmenities)
                .rooms(rooms)
                .address(address)
                .propertyStatus(property.getPropertyStatus())
                .build();
    }

    private InterserviceAddressDTO toInterserviceAddressDTO(AddressEntity address){
        if(address==null){
            return null;
        }
        return InterserviceAddressDTO.builder()
                .address(address.getAddress())
                .landmark(address.getLandmark())
                .state(address.getState())
                .pinCode(address.getPinCode())
                .longitude(address.getLongitude())
                .latitude(address.getLatitude())
                .city(address.getCity())
                .build();
    }

    private List<InterserviceAmenityDTO> toPropertyAmenities(List<PropertyAmenitiesEntity> propertyAmenities){
        List<InterserviceAmenityDTO> amenities=new ArrayList<>();
        for(PropertyAmenitiesEntity propertyAmenity : propertyAmenities){
            if(propertyAmenity.getAmenity()==null){
                continue;
            }
            InterserviceAmenityDTO dto=InterserviceAmenityDTO.builder()
                    .amenityId(propertyAmenity.getAmenity().getId())
                    .amenityName(propertyAmenity.getAmenity().getAmenityName())
                    .build();
            amenities.add(dto);
        }
        return amenities;
    }

    private List<InterserviceAmenityDTO> toRoomAmenities(List<RoomAmenitiesEntity> roomAmenities){
        List<InterserviceAmenityDTO> amenities=new ArrayList<>();
        for(RoomAmenitiesEntity roomAmenity : roomAmenities){
            if(roomAmenity.getAmenity()==null){
                continue;
            }
            InterserviceAmenityDTO dto=InterserviceAmenityDTO.builder()
                    .amenityId(roomAmenity.getAmenity().getId())
                    .amenityName(roomAmenity.getAmenity().getAmenityName())
                    .build();
            amenities.add(dto);
        }
        return amenities;
    }

    @Override
    public InterserviceRoomDTO toInterserviceRoomDTO(RoomEntity room){
        List<InterserviceAmenityDTO> roomAmenities=toRoomAmenities(room.getRoomAmenities());
        List<String> imagesUrl=new ArrayList<>();
        for(RoomImageEntity image :room.getRoomImagesURL()){
            imagesUrl.add(image.getRoomImageUrl());
        }
        return InterserviceRoomDTO.builder()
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
                .roomThumbnailImageURL(room.getRoomThumbnailImageURL())
                .roomImagesURL(imagesUrl)
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .activeStatusEnums(room.getActiveStatusEnums())
                .roomAmenities(roomAmenities)
                .build();
    }
}
