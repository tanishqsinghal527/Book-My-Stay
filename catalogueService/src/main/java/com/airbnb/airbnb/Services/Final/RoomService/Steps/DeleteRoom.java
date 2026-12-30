package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Entities.RoomImageEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Producers.KafkaProducer;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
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
public class DeleteRoom implements IRoomSteps{

    private final RoomRepository roomRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final PropertyRepository propertyRepository;
    private final IRedisService redisService;
    private final IElasticSearchService elasticSearchService;
    private final KafkaProducer kafkaProducer;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID roomId=(UUID)context.get("roomId");
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()-> new NotFoundException("Room with Id: "+roomId +" not found"));
        UUID hostId=(UUID) context.get("hostId");
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this room");
        }
            if(registrationStepStatusService.getRegistrationStatusEnums(roomId)!= RegistrationStatusEnums.COMPLETED){
            throw new InvalidException("Registration not completed so you can only cancel registration");
        }
        PropertyEntity property=room.getProperty();
        List<RoomImageEntity> roomImages=new ArrayList<>(room.getRoomImagesURL());
        String thumbnailImagePublicId=room.getRoomThumbnailImagePublicId();
        property.getRooms().remove(room);
        propertyRepository.save(property);
        roomRepository.delete(room);
        deleteImagesFromCloudinary(roomImages,thumbnailImagePublicId);
        UUID propertyId=property.getId();
        deletePropertyFromRedis(propertyId);
        refreshElasticSearch(propertyId);
        deleteRoomFromAvailabilityProduceEvent(propertyId,room);
        return "Room deleted successfully";
    }

    private void deleteImagesFromCloudinary(List<RoomImageEntity> images,String thumbnailImagePublicId){
        for(RoomImageEntity image : images){
            if(image.getPublicId()!=null && !image.getPublicId().isBlank()){
                kafkaProducer.deleteImagesPublisher(image.getPublicId());
            }
        }
        if(thumbnailImagePublicId!=null && !thumbnailImagePublicId.isBlank()){
            kafkaProducer.deleteImagesPublisher(thumbnailImagePublicId);
        }
    }

    private void deleteRoomFromAvailabilityProduceEvent(UUID propertyId, RoomEntity room){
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
                    .roomVerificationStatus(room.getRoomVerificationStatus())
                    .build();
            kafkaProducer.deleteFromAvailabilityPublisher(event);
            log.info("room with id: {} added to deleteRoomFromAvailabilityProduceEvent ",room.getId());

    }

    private void deletePropertyFromRedis(UUID propertyId){
        log.info("deleting from redis");
        redisService.deletePropertyById(propertyId);
    }

    private void refreshElasticSearch(UUID propertyId){
        log.info("deleting from elastic search");
        elasticSearchService.deletePropertyById(propertyId);
        elasticSearchService.addPropertyById(propertyId);
    }
}
