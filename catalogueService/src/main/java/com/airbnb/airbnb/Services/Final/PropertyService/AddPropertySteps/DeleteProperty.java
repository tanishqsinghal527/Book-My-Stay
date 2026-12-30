package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.PropertyImageEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Producers.KafkaProducer;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Slf4j
public class DeleteProperty implements IStep{

    private final PropertyRepository propertyRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final IElasticSearchService elasticSearchService;
    private final IRedisService redisService;
    private final KafkaProducer kafkaProducer;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId=(UUID) (map.get("propertyId"));
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()-> new NotFoundException("Property with Id: "+propertyId +" not found"));
        UUID hostId=(UUID) map.get("hostId");
        // Verification
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        if(registrationStepStatusService.getRegistrationStatusEnums(propertyId)!= RegistrationStatusEnums.COMPLETED){
            throw new InvalidException("Registration not completed so you can only cancel registration, not delete the property");
        }
        List<RoomEntity> rooms=new ArrayList<>(property.getRooms());
        List<PropertyImageEntity> propertyImages=new ArrayList<>(property.getPropertyImagesURL());
        String thumbnailImagePublicId=property.getThumbnailImagePublicId();
        String licenceImagePublicId=property.getLicenceImagePublicId();
        propertyRepository.delete(property);
        deleteImageFromCloudinary(propertyImages,thumbnailImagePublicId,licenceImagePublicId);
        removeFromRedis(propertyId);
        removeFromElasticSearch(propertyId);
        deleteRoomFromAvailabilityProduceEvent(propertyId,rooms);
        return true;
    }

    private void deleteImageFromCloudinary(List<PropertyImageEntity> propertyImages,String thumbnailImagePublicId,String licenceImagePublicId){
        for(PropertyImageEntity propertyImage:propertyImages){
            if(propertyImage.getPublicId()!=null && !propertyImage.getPublicId().isBlank()){
                kafkaProducer.deleteImagesPublisher(propertyImage.getPublicId());
            }
        }
        if(thumbnailImagePublicId!=null && !thumbnailImagePublicId.isBlank()){
            kafkaProducer.deleteImagesPublisher(thumbnailImagePublicId);
        }
        if(licenceImagePublicId!=null && !licenceImagePublicId.isBlank()){
            kafkaProducer.deleteImagesPublisher(licenceImagePublicId);
        }
    }

    private void deleteRoomFromAvailabilityProduceEvent(UUID propertyId,List<RoomEntity> rooms){
        for(RoomEntity room : rooms){
                BookingServiceKafkaEvent event= BookingServiceKafkaEvent.builder()
                        .propertyId(propertyId)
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
                        .roomActiveStatus(room.getActiveStatusEnums())
                        .build();
                kafkaProducer.deleteFromAvailabilityPublisher(event);
                log.info("room with id: {} added to deleteRoomFromAvailabilityProduceEvent ",room.getId());
        }

    }

    private void removeFromElasticSearch(UUID propertyId){
        log.info("removing from elastic search");
        elasticSearchService.deletePropertyById(propertyId);
    }

    private void removeFromRedis(UUID propertyId){
        log.info("removing from redis");
        redisService.deletePropertyById(propertyId);
    }
}
