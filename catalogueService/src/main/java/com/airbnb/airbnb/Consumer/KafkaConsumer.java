package com.airbnb.airbnb.Consumer;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Exceptions.Exception.NonRetryableEventException;
import com.airbnb.airbnb.Gateway.IBookingServiceGateway;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumer {

    private final IRedisService redisService;
    private final ObjectMapper objectMapper;
    private final IBookingServiceGateway bookingServiceGateway;
    private final IImageServiceGateway imageServiceGateway;
    private final ImageCleanupService imageCleanupService;
    private final IElasticSearchService elasticSearchService;

    private BookingServiceKafkaEvent parseBookingEvent(String payload) {
        if (payload == null || payload.isBlank()) {
            throw new NonRetryableEventException("Empty booking event payload");
        }
        try {
            BookingServiceKafkaEvent event = objectMapper.readValue(payload, BookingServiceKafkaEvent.class);
            if (event.getRoomId() == null) {
                throw new NonRetryableEventException("Booking event missing roomId");
            }
            return event;
        } catch (JsonProcessingException e) {
            throw new NonRetryableEventException("Invalid JSON payload for BookingServiceKafkaEvent", e);
        }
    }

    private UUID parseUuid(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new NonRetryableEventException("Empty " + fieldName);
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            throw new NonRetryableEventException("Invalid UUID for " + fieldName + ": " + value, e);
        }
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.ADD_TO_REDIS_TOPIC,
            groupId = AddPropertyKafkaConfig.ADD_TO_REDIS_GROUP_ID,
            containerFactory = "addToRedisKafkaListenerContainerFactory")
    public void addToRedisConsumeEvent(String propertyId) {
        log.info("add to redis event consumed {}", propertyId);
        UUID id = parseUuid(propertyId, "propertyId");
        redisService.writeByPropertyId(id);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "deleteRoomFromAvailabilityKafkaListenerContainerFactory")
    public void deleteFromAvailabilityConsumeEvent(String payload) {
        log.info("delete from avail event consumed {}", payload);
        BookingServiceKafkaEvent event = parseBookingEvent(payload);
        bookingServiceGateway.deleteRoomFromAvailability(event);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "addRoomsForAvailabilityKafkaListenerContainerFactory")
    public void addRoomsForAvailabilityConsumeEvent(String payload) {
        log.info("add to avail event consumed {}", payload);
        BookingServiceKafkaEvent event = parseBookingEvent(payload);
        bookingServiceGateway.addRoomsForAvailability(event);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "changeAvailabilityStatusKafkaListenerContainerFactory")
    public void changeAvailabilityStatusConsumeEvent(String payload) {
        log.info("change avail event consumed {}", payload);
        BookingServiceKafkaEvent event = parseBookingEvent(payload);
        bookingServiceGateway.changeAvailabilityStatus(event);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.DELETE_IMAGE_FROM_CLOUDINARY_TOPIC,
            groupId = AddPropertyKafkaConfig.CLOUDINARY_DELETE_GROUP_ID,
            containerFactory = "deleteImagesKafkaListenerContainerFactory")
    public void deleteImagesConsumeEvent(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw new NonRetryableEventException("Image deletion event received blank publicId");
        }
        String trimmedPublicId = publicId.trim();
        if (imageCleanupService.isPublicIdStillReferenced(trimmedPublicId)) {
            log.info("Skipping deletion of image publicId={} because it is still referenced", trimmedPublicId);
            return;
        }
        imageServiceGateway.deleteImageByPublicId(trimmedPublicId);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC,
            groupId = AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_GROUP_ID,
            containerFactory = "syncElasticsearchKafkaListenerContainerFactory")
    public void syncElasticsearchConsumeEvent(String propertyId) {
        log.info("sync elasticsearch event consumed {}", propertyId);
        UUID id = parseUuid(propertyId, "propertyId");
        elasticSearchService.upsertPropertyById(id);
    }
}
