package com.airbnb.airbnb.Events;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.OutboxEventEntity;
import com.airbnb.airbnb.Enums.OutboxStatusEnum;
import com.airbnb.airbnb.Repository.WriteRepositories.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private static final int MAX_RETRIES = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public UUID enqueue(String topic, String messageKey, String payload) {
        if (topic == null || topic.isBlank() || payload == null) {
            throw new IllegalArgumentException("Outbox topic and payload are required");
        }
        String key = (messageKey == null || messageKey.isBlank()) ? UUID.randomUUID().toString() : messageKey;
        OutboxEventEntity entity = OutboxEventEntity.builder()
                .topic(topic)
                .messageKey(key)
                .payload(payload)
                .status(OutboxStatusEnum.PENDING)
                .retryCount(0)
                .nextAttemptAt(Instant.now())
                .build();
        entity = outboxEventRepository.save(entity);
        eventPublisher.publishEvent(new OutboxDispatchEvent(entity.getId()));
        return entity.getId();
    }

    @Transactional
    public UUID enqueueBookingEvent(String topic, BookingServiceKafkaEvent event) {
        try {
            String key = event.getRoomId() != null
                    ? event.getRoomId().toString()
                    : (event.getPropertyId() != null ? event.getPropertyId().toString() : UUID.randomUUID().toString());
            String payload = objectMapper.writeValueAsString(event);
            return enqueue(topic, key, payload);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize BookingServiceKafkaEvent for topic " + topic, e);
        }
    }

    @Transactional
    public void enqueueImageDeletion(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        enqueue(AddPropertyKafkaConfig.DELETE_IMAGE_FROM_CLOUDINARY_TOPIC, publicId, publicId);
    }

    @Transactional
    public void enqueuePropertyCacheWarm(UUID propertyId) {
        if (propertyId == null) {
            return;
        }
        enqueue(AddPropertyKafkaConfig.ADD_TO_REDIS_TOPIC, propertyId.toString(), propertyId.toString());
    }

    @Transactional
    public void enqueueSearchSync(UUID propertyId) {
        if (propertyId == null) {
            return;
        }
        enqueue(AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC, propertyId.toString(), propertyId.toString());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markPublished(UUID eventId) {
        outboxEventRepository.findById(eventId).ifPresent(entity -> {
            entity.setStatus(OutboxStatusEnum.PUBLISHED);
            entity.setLastError(null);
            outboxEventRepository.save(entity);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID eventId, Throwable ex) {
        outboxEventRepository.findById(eventId).ifPresent(entity -> {
            int retries = entity.getRetryCount() + 1;
            entity.setRetryCount(retries);
            String errorMsg = ex != null && ex.getMessage() != null ? ex.getMessage() : String.valueOf(ex);
            entity.setLastError(errorMsg.length() > 1000 ? errorMsg.substring(0, 1000) : errorMsg);
            if (retries >= MAX_RETRIES) {
                entity.setStatus(OutboxStatusEnum.FAILED);
                log.error("Outbox event {} exhausted retries for topic {} key {}", eventId, entity.getTopic(), entity.getMessageKey(), ex);
            } else {
                long delaySeconds = Math.min(300L, (long) Math.pow(2, retries) * 2L);
                entity.setNextAttemptAt(Instant.now().plusSeconds(delaySeconds));
                log.warn("Outbox event {} failed (attempt {}/{}), retrying in {}s for topic {} key {}",
                        eventId, retries, MAX_RETRIES, delaySeconds, entity.getTopic(), entity.getMessageKey(), ex);
            }
            outboxEventRepository.save(entity);
        });
    }

    public void dispatch(UUID eventId) {
        OutboxEventEntity entity = outboxEventRepository.findById(eventId).orElse(null);
        if (entity == null || entity.getStatus() != OutboxStatusEnum.PENDING) {
            return;
        }
        try {
            kafkaTemplate.send(entity.getTopic(), entity.getMessageKey(), entity.getPayload())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            markFailed(eventId, ex);
                        } else {
                            if (result != null && result.getRecordMetadata() != null) {
                                log.info("Kafka message published: topic={} key={} partition={} offset={}",
                                        result.getRecordMetadata().topic(),
                                        entity.getMessageKey(),
                                        result.getRecordMetadata().partition(),
                                        result.getRecordMetadata().offset());
                            }
                            markPublished(eventId);
                        }
                    });
        } catch (Exception ex) {
            markFailed(eventId, ex);
        }
    }

    @Scheduled(fixedDelay = 10000)
    public void pollAndDispatchPending() {
        List<OutboxEventEntity> pending = outboxEventRepository
                .findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        OutboxStatusEnum.PENDING,
                        Instant.now(),
                        PageRequest.of(0, 50));
        for (OutboxEventEntity entity : pending) {
            dispatch(entity.getId());
        }
    }
}
