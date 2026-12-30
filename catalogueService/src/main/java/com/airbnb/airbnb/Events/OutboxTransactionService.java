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

    public record ClaimedEvent(OutboxEventEntity entity, UUID claimToken) {
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<ClaimedEvent> claimForProcessing(UUID eventId, String workerId, Instant now, Instant staleBefore) {
        UUID claimToken = UUID.randomUUID();
        int claimed = outboxEventRepository.claimEvent(eventId, workerId, claimToken, now, staleBefore);
        if (claimed != 1) {
            return Optional.empty();
        }
        return outboxEventRepository.findById(eventId).map(e -> new ClaimedEvent(e, claimToken));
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
    public boolean markPublished(UUID eventId, UUID claimToken) {
        int updated = outboxEventRepository.markPublishedIfClaimMatches(eventId, claimToken, Instant.now());
        if (updated == 0) {
            log.info("Ignoring stale publish callback for eventId={} claimToken={}", eventId, claimToken);
            return false;
        }
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean markFailed(UUID eventId, UUID claimToken, Throwable ex) {
        Optional<OutboxEventEntity> opt = outboxEventRepository.findById(eventId);
        if (opt.isEmpty()) {
            return false;
        }
        OutboxEventEntity entity = opt.get();
        int retries = entity.getRetryCount() + 1;
        String errorMsg = ex != null && ex.getMessage() != null ? ex.getMessage() : String.valueOf(ex);
        String truncated = errorMsg.length() > 1000 ? errorMsg.substring(0, 1000) : errorMsg;
        OutboxStatusEnum newStatus = retries >= MAX_RETRIES ? OutboxStatusEnum.FAILED : OutboxStatusEnum.PENDING;
        long delaySeconds = Math.min(300L, (long) Math.pow(2, retries) * 2L);
        Instant nextAttempt = retries >= MAX_RETRIES ? entity.getNextAttemptAt() : Instant.now().plusSeconds(delaySeconds);

        int updated = outboxEventRepository.markFailedIfClaimMatches(
                eventId, claimToken, newStatus, retries, nextAttempt, truncated);
        if (updated == 0) {
            log.info("Ignoring stale failure callback for eventId={} claimToken={}", eventId, claimToken);
            return false;
        }
        if (newStatus == OutboxStatusEnum.FAILED) {
            log.error("Outbox event {} exhausted retries for topic {} key {}", eventId, entity.getTopic(), entity.getMessageKey(), ex);
        } else {
            log.warn("Outbox event {} failed (attempt {}/{}), retrying in {}s for topic {} key {}",
                    eventId, retries, MAX_RETRIES, delaySeconds, entity.getTopic(), entity.getMessageKey(), ex);
        }
        return true;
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
        entity.setClaimToken(null);
        outboxEventRepository.save(entity);
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int purgePublishedBefore(Instant cutoff) {
        return outboxEventRepository.deletePublishedBefore(cutoff);
    }
}
