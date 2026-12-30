package com.airbnb.airbnb.Events;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.OutboxEventEntity;
import com.airbnb.airbnb.Enums.OutboxStatusEnum;
import com.airbnb.airbnb.Repository.WriteRepositories.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final String workerId = UUID.randomUUID().toString();

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxTransactionService outboxTransactionService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${outbox.processing.timeout.seconds:60}")
    private long processingTimeoutSeconds;

    @Value("${outbox.retention.days:7}")
    private long retentionDays;

    @Transactional
    public UUID enqueue(String topic, String messageKey, String payload) {
        return enqueue(topic, messageKey, payload, null, null);
    }

    @Transactional
    public UUID enqueue(String topic, String messageKey, String payload, UUID aggregateId, Long aggregateVersion) {
        if (topic == null || topic.isBlank() || payload == null) {
            throw new IllegalArgumentException("Outbox topic and payload are required");
        }
        String key = (messageKey == null || messageKey.isBlank()) ? UUID.randomUUID().toString() : messageKey;
        OutboxEventEntity entity = OutboxEventEntity.builder()
                .eventId(UUID.randomUUID())
                .aggregateId(aggregateId)
                .aggregateVersion(aggregateVersion)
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
            UUID eventId = event.getEventId() != null ? event.getEventId() : UUID.randomUUID();
            event.setEventId(eventId);
            String key = event.getRoomId() != null
                    ? event.getRoomId().toString()
                    : (event.getPropertyId() != null ? event.getPropertyId().toString() : UUID.randomUUID().toString());
            String payload = objectMapper.writeValueAsString(event);
            OutboxEventEntity entity = OutboxEventEntity.builder()
                    .eventId(eventId)
                    .aggregateId(event.getRoomId())
                    .aggregateVersion(event.getRoomVersion())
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
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize BookingServiceKafkaEvent for topic " + topic, e);
        }
    }

    @Transactional
    public void enqueueDurableCacheAndSearchSync(UUID propertyId, boolean refreshFeed, Long dataVersion) {
        if (propertyId == null) {
            return;
        }
        String redisPayload = propertyId + ":" + refreshFeed;
        enqueue(AddPropertyKafkaConfig.INVALIDATE_REDIS_TOPIC, propertyId.toString(), redisPayload, propertyId, dataVersion);
        enqueue(AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC, propertyId.toString(), propertyId.toString(), propertyId, dataVersion);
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
        enqueue(AddPropertyKafkaConfig.ADD_TO_REDIS_TOPIC, propertyId.toString(), propertyId.toString(), propertyId, null);
    }

    @Transactional
    public void enqueueSearchSync(UUID propertyId) {
        if (propertyId == null) {
            return;
        }
        enqueue(AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC, propertyId.toString(), propertyId.toString(), propertyId, null);
    }

    public void enqueueFreshSearchAndCacheSync(UUID propertyId) {
        if (propertyId == null) {
            return;
        }
        OutboxEventEntity saved = outboxTransactionService.enqueueFresh(
                AddPropertyKafkaConfig.SYNC_ELASTICSEARCH_TOPIC,
                propertyId.toString(),
                propertyId.toString(),
                propertyId,
                null);
        dispatch(saved.getId());
    }

    public void enqueueFreshRedisInvalidation(UUID propertyId, boolean refreshFeed) {
        if (propertyId == null) {
            return;
        }
        String payload = propertyId + ":" + refreshFeed;
        OutboxEventEntity saved = outboxTransactionService.enqueueFresh(
                AddPropertyKafkaConfig.INVALIDATE_REDIS_TOPIC,
                propertyId.toString(),
                payload,
                propertyId,
                null);
        dispatch(saved.getId());
    }

    public void dispatch(UUID eventId) {
        Instant now = Instant.now();
        Instant staleBefore = now.minusSeconds(processingTimeoutSeconds);
        Optional<OutboxTransactionService.ClaimedEvent> claimedOpt =
                outboxTransactionService.claimForProcessing(eventId, workerId, now, staleBefore);
        if (claimedOpt.isEmpty()) {
            return;
        }
        OutboxEventEntity entity = claimedOpt.get().entity();
        UUID claimToken = claimedOpt.get().claimToken();
        try {
            ProducerRecord<String, String> record = new ProducerRecord<>(entity.getTopic(), entity.getMessageKey(), entity.getPayload());
            record.headers().add("x-event-id", entity.getEventId().toString().getBytes(StandardCharsets.UTF_8));
            if (entity.getAggregateVersion() != null) {
                record.headers().add("x-aggregate-version",
                        entity.getAggregateVersion().toString().getBytes(StandardCharsets.UTF_8));
            }
            kafkaTemplate.send(record)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            outboxTransactionService.markFailed(eventId, claimToken, ex);
                        } else {
                            if (result != null && result.getRecordMetadata() != null) {
                                log.info("Kafka message published: eventId={} topic={} key={} partition={} offset={}",
                                        entity.getEventId(),
                                        result.getRecordMetadata().topic(),
                                        entity.getMessageKey(),
                                        result.getRecordMetadata().partition(),
                                        result.getRecordMetadata().offset());
                            }
                            outboxTransactionService.markPublished(eventId, claimToken);
                        }
                    });
        } catch (Exception ex) {
            outboxTransactionService.markFailed(eventId, claimToken, ex);
        }
    }

    @Scheduled(fixedDelay = 10000)
    public void pollAndDispatchPending() {
        Instant now = Instant.now();
        Instant staleBefore = now.minusSeconds(processingTimeoutSeconds);
        List<OutboxEventEntity> claimable = outboxEventRepository.findClaimableEvents(
                now, staleBefore, PageRequest.of(0, 50));
        for (OutboxEventEntity entity : claimable) {
            dispatch(entity.getId());
        }
    }

    @Scheduled(cron = "0 30 2 * * *")
    public void cleanupPublishedEvents() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        int deleted = outboxTransactionService.purgePublishedBefore(cutoff);
        log.info("Purged {} published outbox events older than {} days", deleted, retentionDays);
    }

    public boolean retryFailedEvent(UUID eventId) {
        boolean reset = outboxTransactionService.retryFailedEvent(eventId);
        if (reset) {
            dispatch(eventId);
        }
        return reset;
    }
}
