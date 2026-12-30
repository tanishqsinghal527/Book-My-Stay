package com.airbnb.airbnb.Services.Final.AmenityService;

import com.airbnb.airbnb.DTO.AmenityResDTO;
import com.airbnb.airbnb.DTO.GetAllAmenitiesResDTO;
import com.airbnb.airbnb.Entities.AmenityEntity;
import com.airbnb.airbnb.Entities.PropertyAmenitiesEntity;
import com.airbnb.airbnb.Entities.RoomAmenitiesEntity;
import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.AmenityRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AmenityService implements IAmenityService {

    private final AmenityRepository amenityRepository;
    private final PropertyRepository propertyRepository;
    private final OutboxService outboxService;

    @Override
    public GetAllAmenitiesResDTO getAllRoomAmenities() {
        List<AmenityEntity> amenities=amenityRepository.findByAmenityType(AmenityTypeEnums.ROOM_AMENITY)
                .orElse(List.of());
        if(amenities.isEmpty()){
            throw new NotFoundException("Room Amenities not found");
        }
        return GetAllAmenitiesResDTO.builder().amenities(
                amenities.stream().map(amenity->{
                    return AmenityResDTO.builder()
                            .amenityId(amenity.getId())
                            .amenityName(amenity.getAmenityName())
                            .build();
                }).toList()).build();
    }

    @Override
    public GetAllAmenitiesResDTO getAllPropertyAmenities() {
        List<AmenityEntity> amenities=amenityRepository.findByAmenityType(AmenityTypeEnums.PROPERTY_AMENITY)
                .orElse(List.of());
        if(amenities.isEmpty()){
            throw new NotFoundException("Property Amenities not found");
        }
        return GetAllAmenitiesResDTO.builder().amenities(
                amenities.stream().map(amenity->{
                    return AmenityResDTO.builder()
                            .amenityId(amenity.getId())
                            .amenityName(amenity.getAmenityName())
                            .build();
                }).toList()).build();
    }

//    private AmenityResDTO getAmenityById(UUID amenityId) {
//        AmenityEntity amenity=amenityRepository.findById(amenityId)
//                .orElseThrow(()-> new NotFoundException("Amenity with id:not found"));
//        return AmenityResDTO.builder()
//                .amenityId(amenity.getId())
//                .amenityName(amenity.getAmenityName())
//                .build();
//    }

    @Override
    @Transactional
    public String addAmenity(String amenityName, AmenityTypeEnums amenityType) {
        AmenityEntity amenity=AmenityEntity.builder()
                .amenityName(amenityName)
                .amenityType(amenityType)
                .build();
        log.info(" "+amenity);
        amenity=amenityRepository.save(amenity);
        return "Amenity "+amenityName +" Added Successfully with id: "+amenity.getId();
    }



    @Override
    @Transactional
    public String deleteAmenity(UUID amenityId) {
        AmenityEntity amenity = amenityRepository.findById(amenityId)
                .orElseThrow(() -> new NotFoundException("Amenity with id: " + amenityId + " not found"));
        Set<UUID> affectedPropertyIds = new LinkedHashSet<>();
        if (amenity.getPropertyAmenities() != null) {
            for (PropertyAmenitiesEntity pa : amenity.getPropertyAmenities()) {
                if (pa.getProperty() != null && pa.getProperty().getId() != null) {
                    affectedPropertyIds.add(pa.getProperty().getId());
                }
            }
        }
        if (amenity.getRoomAmenities() != null) {
            for (RoomAmenitiesEntity ra : amenity.getRoomAmenities()) {
                if (ra.getRoom() != null && ra.getRoom().getProperty() != null && ra.getRoom().getProperty().getId() != null) {
                    affectedPropertyIds.add(ra.getRoom().getProperty().getId());
                }
            }
        }
        amenityRepository.delete(amenity);
        for (UUID propertyId : affectedPropertyIds) {
            Long version = propertyRepository.findByIdForUpdate(propertyId)
                    .map(p -> {
                        p.bumpVersion();
                        propertyRepository.save(p);
                        return p.getDataVersion();
                    })
                    .orElse(null);
            outboxService.enqueueDurableCacheAndSearchSync(propertyId, true, version);
        }
        return "Amenity Deleted Successfully";
    }

}
