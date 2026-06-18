package com.airbnb.airbnb.Consumer;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Gateway.IBookingServiceGateway;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumer {

    private final IRedisService redisService;
    private final ObjectMapper objectMapper;
    private final IBookingServiceGateway bookingServiceGateway;

    @KafkaListener(topics = AddPropertyKafkaConfig.ADD_TO_REDIS_TOPIC,
            groupId = AddPropertyKafkaConfig.ADD_TO_REDIS_GROUP_ID,
            containerFactory = "addToRedisKafkaListenerContainerFactory" )
    public void addToRedisConsumeEvent(String propertyId){
        log.info("add to redis event consumed {}",propertyId);
        redisService.writeByPropertyId(UUID.fromString(propertyId));
    }


    @KafkaListener(topics = AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "deleteRoomFromAvailabilityKafkaListenerContainerFactory")
    public void deleteFromAvailabilityConsumeEvent(String payload) {
        try {
            BookingServiceKafkaEvent event=objectMapper.readValue(payload, BookingServiceKafkaEvent.class);
            log.info("delete from avail event consumed {}",payload);
//            bookingServiceGateway.deleteRoomFromAvailability(event);
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "addRoomsForAvailabilityKafkaListenerContainerFactory")
    public void addRoomsForAvailabilityConsumeEvent(String payload) {
        try {
            BookingServiceKafkaEvent event=objectMapper.readValue(payload, BookingServiceKafkaEvent.class);
            log.info("add to avail event consumed {}",payload);
//            bookingServiceGateway.addRoomsForAvailability(event);
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "changeAvailabilityStatusKafkaListenerContainerFactory")
    public void changeAvailabilityStatusConsumeEvent(String payload) {
        try {
            BookingServiceKafkaEvent event=objectMapper.readValue(payload, BookingServiceKafkaEvent.class);
            log.info("change avail event consumed {}",payload);
//            bookingServiceGateway.changeAvailabilityStatus(event.getRoomId(),event.getRoomActiveStatus());
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.CLOUDINARY_DELETE_TOPIC,
            groupId = AddPropertyKafkaConfig.CLOUDINARY_DELETE_GROUP_ID,
            containerFactory = "deleteImagesKafkaListenerContainerFactory")
    public void deleteImagesConsumeEvent(String publicId) {
        try {
            BookingServiceKafkaEvent event=objectMapper.readValue(publicId, BookingServiceKafkaEvent.class);
            log.info("change avail event consumed {}",publicId);
//            add gateway to image service
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
