package com.airbnb.airbnb.Consumer;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.ProcessedEventEntity;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NonRetryableEventException;
import com.airbnb.airbnb.Gateway.IBookingServiceGateway;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Repository.WriteRepositories.ProcessedEventRepository;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import com.airbnb.airbnb.Services.Final.RoomService.RoomModifyService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import java.time.Instant;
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
    private final ProcessedEventRepository processedEventRepository;
    private final RoomModifyService roomModifyService;

    private UUID parseOptionalEventId(String eventIdHeader) {
        if (eventIdHeader == null || eventIdHeader.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(eventIdHeader.trim());
        } catch (IllegalArgumentException e) {
            log.warn("Ignoring malformed x-event-id header: {}", eventIdHeader);
            return null;
        }
    }

    private boolean isAlreadyProcessed(UUID eventId) {
        if (eventId == null) {
            return false;
        }
        return processedEventRepository.existsById(eventId);
    }

    private void markProcessed(UUID eventId, String topic) {
        if (eventId == null) {
            return;
        }
        processedEventRepository.save(ProcessedEventEntity.builder()
                .eventId(eventId)
                .topic(topic)
                .processedAt(Instant.now())
                .build());
    }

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
    public void addToRedisConsumeEvent(
            String propertyId,
            @Header(name = "x-event-id", required = false) String eventIdHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate add-to-redis eventId={}", eventId);
            return;
        }
        UUID id = parseUuid(propertyId, "propertyId");
        redisService.writeByPropertyId(id);
        markProcessed(eventId, AddPropertyKafkaConfig.ADD_TO_REDIS_TOPIC);
    }

    public void addToRedisConsumeEvent(String propertyId) {
        addToRedisConsumeEvent(propertyId, null);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "deleteRoomFromAvailabilityKafkaListenerContainerFactory")
    public void deleteFromAvailabilityConsumeEvent(
            String payload,
            @Header(name = "x-event-id", required = false) String eventIdHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate delete-room eventId={}", eventId);
            return;
        }
        BookingServiceKafkaEvent event = parseBookingEvent(payload);
        if (event.getEventId() == null) {
            event.setEventId(eventId);
        }
        bookingServiceGateway.deleteRoomFromAvailability(event);
        markProcessed(eventId, AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC);
    }

    public void deleteFromAvailabilityConsumeEvent(String payload) {
        deleteFromAvailabilityConsumeEvent(payload, null);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "addRoomsForAvailabilityKafkaListenerContainerFactory")
    public void addRoomsForAvailabilityConsumeEvent(
            String payload,
            @Header(name = "x-event-id", required = false) String eventIdHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate add-room eventId={}", eventId);
            return;
        }
        BookingServiceKafkaEvent event = parseBookingEvent(payload);
        if (event.getEventId() == null) {
            event.setEventId(eventId);
        }
        bookingServiceGateway.addRoomsForAvailability(event);
        markProcessed(eventId, AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC);
    }

    public void addRoomsForAvailabilityConsumeEvent(String payload) {
        addRoomsForAvailabilityConsumeEvent(payload, null);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
            groupId = AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_GROUP_ID,
            containerFactory = "changeAvailabilityStatusKafkaListenerContainerFactory")
    public void changeAvailabilityStatusConsumeEvent(
            String payload,
            @Header(name = "x-event-id", required = false) String eventIdHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate change-status eventId={}", eventId);
            return;
        }
        BookingServiceKafkaEvent event = parseBookingEvent(payload);
        if (event.getEventId() == null) {
            event.setEventId(eventId);
        }
        try {
            bookingServiceGateway.changeAvailabilityStatus(event);
            roomModifyService.confirmStockSynced(event.getRoomId(), event.getNoOfRooms(), event.getRoomVersion());
        } catch (ConflictException conflictEx) {
            if (conflictEx.getMessage() != null && conflictEx.getMessage().contains("STOCK_CONFLICT:")) {
                log.warn("BookingService rejected stock update for roomId={}: {}; compensating catalogueService",
                        event.getRoomId(), conflictEx.getMessage());
                roomModifyService.revertRejectedStockChange(event.getRoomId(), event.getRoomVersion(), conflictEx.getMessage());
            } else {
                throw conflictEx;
            }
        }
        markProcessed(eventId, AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC);
    }

    public void changeAvailabilityStatusConsumeEvent(String payload) {
        changeAvailabilityStatusConsumeEvent(payload, null);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.DELETE_IMAGE_FROM_CLOUDINARY_TOPIC,
            groupId = AddPropertyKafkaConfig.CLOUDINARY_DELETE_GROUP_ID,
            containerFactory = "deleteImagesKafkaListenerContainerFactory")
    public void deleteImagesConsumeEvent(
            String publicId,
            @Header(name = "x-event-id", required = false) String eventIdHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate delete-image eventId={}", eventId);
            return;
        }
        if (publicId == null || publicId.isBlank()) {
            throw new NonRetryableEventException("Image deletion event received blank publicId");
        }
        String trimmedPublicId = publicId.trim();
        if (imageCleanupService.isPublicIdStillReferenced(trimmedPublicId)) {
            log.info("Skipping deletion of image publicId={} because it is still referenced", trimmedPublicId);
            markProcessed(eventId, AddPropertyKafkaConfig.DELETE_IMAGE_FROM_CLOUDINARY_TOPIC);
            return;
        }
        imageServiceGateway.deleteImageByPublicId(trimmedPublicId);
        markProcessed(eventId, AddPropertyKafkaConfig.DELETE_IMAGE_FROM_CLOUDINARY_TOPIC);
    }

    public void deleteImagesConsumeEvent(String publicId) {
        deleteImagesConsumeEvent(publicId, null);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC,
            groupId = AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_GROUP_ID,
            containerFactory = "syncElasticsearchKafkaListenerContainerFactory")
    public void syncElasticsearchConsumeEvent(
            String propertyId,
            @Header(name = "x-event-id", required = false) String eventIdHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate sync-es eventId={}", eventId);
            return;
        }
        UUID id = parseUuid(propertyId, "propertyId");
        elasticSearchService.upsertPropertyById(id);
        markProcessed(eventId, AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC);
    }

    @KafkaListener(topics = AddPropertyKafkaConfig.INVALIDATE_REDIS_TOPIC,
            groupId = AddPropertyKafkaConfig.INVALIDATE_REDIS_GROUP_ID,
            containerFactory = "invalidateRedisKafkaListenerContainerFactory")
    public void invalidateRedisConsumeEvent(
            String payload,
            @Header(name = "x-event-id", required = false) String eventIdHeader,
            @Header(name = "x-aggregate-version", required = false) String aggregateVersionHeader) {
        UUID eventId = parseOptionalEventId(eventIdHeader);
        if (isAlreadyProcessed(eventId)) {
            log.info("Skipping duplicate invalidate-redis eventId={}", eventId);
            return;
        }
        if (payload == null || payload.isBlank()) {
            throw new NonRetryableEventException("Empty invalidate-redis payload");
        }
        String[] parts = payload.split(":", 2);
        UUID propertyId = parseUuid(parts[0], "propertyId");
        boolean refreshFeed = parts.length > 1 && Boolean.parseBoolean(parts[1]);
        Long aggregateVersion = parseOptionalLong(aggregateVersionHeader);
        redisService.deletePropertyById(propertyId, aggregateVersion);
        if (refreshFeed) {
            redisService.invalidateFeed();
        }
        markProcessed(eventId, AddPropertyKafkaConfig.INVALIDATE_REDIS_TOPIC);
    }

    public void invalidateRedisConsumeEvent(String payload, String eventIdHeader) {
        invalidateRedisConsumeEvent(payload, eventIdHeader, null);
    }

    private Long parseOptionalLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
