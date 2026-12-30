package com.airbnb.airbnb.Producers;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Events.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducer {

    private final OutboxService outboxService;

    public void addToRedisPublisher(UUID propertyId) {
        if (propertyId == null) {
            return;
        }
        outboxService.enqueuePropertyCacheWarm(propertyId);
    }

    public void deleteFromAvailabilityPublisher(BookingServiceKafkaEvent event) {
        if (event == null) {
            return;
        }
        outboxService.enqueueBookingEvent(AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC, event);
    }

    public void addRoomsForAvailabilityPublisher(BookingServiceKafkaEvent event) {
        if (event == null) {
            return;
        }
        outboxService.enqueueBookingEvent(AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC, event);
    }

    public void changeAvailabilityStatusPublisher(BookingServiceKafkaEvent event) {
        if (event == null) {
            return;
        }
        outboxService.enqueueBookingEvent(AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC, event);
    }

    public void deleteImagesPublisher(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        outboxService.enqueueImageDeletion(publicId);
    }

    public void syncElasticsearchPublisher(UUID propertyId) {
        if (propertyId == null) {
            return;
        }
        outboxService.enqueueSearchSync(propertyId);
    }
}
