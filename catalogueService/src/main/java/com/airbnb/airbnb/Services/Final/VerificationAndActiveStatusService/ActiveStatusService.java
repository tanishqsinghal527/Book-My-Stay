package com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Producers.KafkaProducer;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActiveStatusService implements IActiveStatusService {

    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final IElasticSearchService elasticSearchService;
    private final KafkaProducer kafkaProducer;
    private final IRedisService redisService;

    @Transactional
    @Override
    public String  updatePropertyStatus(UUID hostId, UUID propertyId, ActiveStatusEnums status){
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property with id: "+propertyId+"not found."));
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        if(status== ActiveStatusEnums.ACTIVE && property.getPropertyVerificationStatus() != VerificationStatusEnums.VERIFIED){
            return "Property Not verified so you can't activate your property";
        }
        property.setPropertyStatus(status);
        propertyRepository.save(property);
        refreshElasticSearch(propertyId); // if property is not verified or not active than it is not added to elastic search
        removeFromRedis(propertyId);
        if(status != ActiveStatusEnums.ACTIVE ){
            List<RoomEntity> rooms=property.getRooms();
            changeRoomStatusToInactiveByPropertyId(propertyId,rooms);
        }
        return "Property status changes to: "+status;
    }

    private String changeRoomStatusToInactiveByPropertyId(UUID propertyId,List<RoomEntity> rooms){
        if(rooms==null || rooms.isEmpty() ){
            return  " no room present in this property";
        }
        roomRepository.updateRoomStatusToInactiveByPropertyId(propertyId);
        log.info("rooms : {}",rooms);
        for(RoomEntity room : rooms){
            if(room.getActiveStatusEnums()==ActiveStatusEnums.ACTIVE){
                changeAvailabilityStatus(room,propertyId,ActiveStatusEnums.INACTIVE);
            }
        }
        return "added to kafka successfully";
    }

    @Transactional
    @Override
    public String changeRoomActiveStatusByRoomId(UUID hostId,UUID roomId, ActiveStatusEnums status){
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()-> new NotFoundException("room with id: "+roomId +" not found"));
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this room");
        }
        if(room.getActiveStatusEnums()==status){
            return "room is already "+status;
        }
        if(status== ActiveStatusEnums.ACTIVE && room.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED){
            return "room Not verified so you can't activate your room";
        }
        if(status== ActiveStatusEnums.ACTIVE && room.getProperty().getPropertyStatus()!=ActiveStatusEnums.ACTIVE){
            throw new InvalidException("Activate Property First");
        }
        room.setActiveStatusEnums(status);
        roomRepository.save(room);
        UUID propertyId=room.getProperty().getId();
        refreshElasticSearch(propertyId);
        removeFromRedis(propertyId);
        if(status==ActiveStatusEnums.ACTIVE){
            addRoomForAvailability(propertyId,room);
        }
        if(status==ActiveStatusEnums.INACTIVE){
            changeAvailabilityStatus(room,propertyId,ActiveStatusEnums.INACTIVE);
        }
        return "Updated successfully";
    }


    public void refreshElasticSearch(UUID propertyId){
        log.info("refreshing elastic search");
        elasticSearchService.deletePropertyById(propertyId);
        elasticSearchService.addPropertyById(propertyId);
    }

    private void removeFromRedis(UUID propertyId){
        redisService.deletePropertyById(propertyId);
    }

    private void changeAvailabilityStatus(RoomEntity room,UUID propertyId,ActiveStatusEnums availabilityStatus){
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
                .roomActiveStatus(availabilityStatus)
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .build();
        kafkaProducer.changeAvailabilityStatusPublisher(event);
    }
    private void addRoomForAvailability(UUID propertyId,RoomEntity room){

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
        kafkaProducer.addRoomsForAvailabilityPublisher(event);
    }
}
