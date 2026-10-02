package com.airbnb.airbnb.Producers;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;


import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducer {

    private final KafkaTemplate<String,String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void addToRedisPublisher(UUID propertyId){
        kafkaTemplate.send(AddPropertyKafkaConfig.ADD_TO_REDIS_TOPIC, propertyId.toString());
    }

    // this producer is called by delete property and delete room
    public void deleteFromAvailabilityPublisher(BookingServiceKafkaEvent event){
        try{
            log.info("adding event to deleteFromAvailabilityPublisher ");
            String payload=objectMapper.writeValueAsString(event);
            kafkaTemplate.send(AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC,payload);
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    public void addRoomsForAvailabilityPublisher(BookingServiceKafkaEvent event){
        try{
            log.info("adding event to addRoomsForAvailabilityPublisher");
            String payload=objectMapper.writeValueAsString(event);
            kafkaTemplate.send(AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC,payload);
        }catch (Exception e){
            e.printStackTrace();
        }
    }
    public void changeAvailabilityStatusPublisher(BookingServiceKafkaEvent event){
        try{
            log.info("adding event to changeAvailabilityStatusPublisher");
            String payload=objectMapper.writeValueAsString(event);
            kafkaTemplate.send(AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,payload);
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    public void deleteImagesPublisher(String publicId){
        try{
            log.info("adding event to changeAvailabilityStatusPublisher");
            kafkaTemplate.send(AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC,publicId);
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
