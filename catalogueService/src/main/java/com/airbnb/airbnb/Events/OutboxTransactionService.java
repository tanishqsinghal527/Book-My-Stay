package com.airbnb.airbnb.Events;

import com.airbnb.airbnb.Entities.OutboxEventEntity;
import com.airbnb.airbnb.Enums.OutboxStatusEnum;
import com.airbnb.airbnb.Repository.WriteRepositories.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxTransactionService {

    private static final int MAX_RETRIES = 5;

    private final OutboxEventRepository outboxEventRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<OutboxEventEntity> claimForProcessing(UUID eventId, String workerId, Instant now, Instant staleBefore) {
        int claimed = outboxEventRepository.claimEvent(eventId, workerId, now, staleBefore);
        if (claimed != 1) {
            return Optional.empty();
        }
        return outboxEventRepository.findById(eventId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OutboxEventEntity enqueueFresh(String topic, String messageKey, String payload, UUID aggregateId, Long aggregateVersion) {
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
        return outboxEventRepository.save(entity);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markPublished(UUID eventId) {
        outboxEventRepository.findById(eventId).ifPresent(entity -> {
            entity.setStatus(OutboxStatusEnum.PUBLISHED);
            entity.setPublishedAt(Instant.now());
            entity.setLockedAt(null);
            entity.setLockedBy(null);
            entity.setLastError(null);
            outboxEventRepository.save(entity);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID eventId, Throwable ex) {
        outboxEventRepository.findById(eventId).ifPresent(entity -> {
            int retries = entity.getRetryCount() + 1;
            entity.setRetryCount(retries);
            entity.setLockedAt(null);
            entity.setLockedBy(null);
            String errorMsg = ex != null && ex.getMessage() != null ? ex.getMessage() : String.valueOf(ex);
            entity.setLastError(errorMsg.length() > 1000 ? errorMsg.substring(0, 1000) : errorMsg);
            if (retries >= MAX_RETRIES) {
                entity.setStatus(OutboxStatusEnum.FAILED);
                log.error("Outbox event {} exhausted retries for topic {} key {}", eventId, entity.getTopic(), entity.getMessageKey(), ex);
            } else {
                entity.setStatus(OutboxStatusEnum.PENDING);
                long delaySeconds = Math.min(300L, (long) Math.pow(2, retries) * 2L);
                entity.setNextAttemptAt(Instant.now().plusSeconds(delaySeconds));
                log.warn("Outbox event {} failed (attempt {}/{}), retrying in {}s for topic {} key {}",
                        eventId, retries, MAX_RETRIES, delaySeconds, entity.getTopic(), entity.getMessageKey(), ex);
            }
            outboxEventRepository.save(entity);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean retryFailedEvent(UUID eventId) {
        Optional<OutboxEventEntity> opt = outboxEventRepository.findById(eventId);
        if (opt.isEmpty() || opt.get().getStatus() != OutboxStatusEnum.FAILED) {
            return false;
        }
        OutboxEventEntity entity = opt.get();
        entity.setStatus(OutboxStatusEnum.PENDING);
        entity.setRetryCount(0);
        entity.setNextAttemptAt(Instant.now());
        entity.setLockedAt(null);
        entity.setLockedBy(null);
        outboxEventRepository.save(entity);
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int purgePublishedBefore(Instant cutoff) {
        return outboxEventRepository.deletePublishedBefore(cutoff);
    }
}
