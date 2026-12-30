package com.airbnb.airbnb.Events;

import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class PostCommitEventListener {

    private final OutboxService outboxService;
    private final IRedisService redisService;
    private final IElasticSearchService elasticSearchService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOutboxDispatch(OutboxDispatchEvent event) {
        try {
            outboxService.dispatch(event.outboxEventId());
        } catch (Exception e) {
            log.warn("Immediate dispatch failed for outbox event {}; poller will retry", event.outboxEventId(), e);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePropertyCacheSync(PropertyCacheSyncEvent event) {
        try {
            redisService.deletePropertyById(event.propertyId());
            if (event.refreshFeed()) {
                redisService.invalidateFeed();
            }
        } catch (Exception e) {
            log.warn("Redis invalidation failed for property {} after commit; scheduling durable retry", event.propertyId(), e);
            try {
                outboxService.enqueueFreshRedisInvalidation(event.propertyId(), event.refreshFeed());
            } catch (Exception outboxEx) {
                log.error("Failed to enqueue Redis invalidation retry for property {}", event.propertyId(), outboxEx);
            }
        }

        try {
            if (event.deleteOnly()) {
                elasticSearchService.deletePropertyById(event.propertyId());
            } else {
                elasticSearchService.upsertPropertyById(event.propertyId());
            }
        } catch (Exception e) {
            log.error("Elasticsearch sync failed for property {} after commit; scheduling durable retry", event.propertyId(), e);
            try {
                outboxService.enqueueFreshSearchAndCacheSync(event.propertyId());
            } catch (Exception outboxEx) {
                log.error("Failed to enqueue Elasticsearch retry for property {}", event.propertyId(), outboxEx);
            }
        }
    }
}
