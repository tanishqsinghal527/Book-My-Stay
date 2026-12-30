package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.OutboxEventEntity;
import com.airbnb.airbnb.Enums.OutboxStatusEnum;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    @Query("SELECT o FROM OutboxEventEntity o " +
            "WHERE (o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PENDING AND o.nextAttemptAt <= :now) " +
            "OR (o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PROCESSING AND o.lockedAt <= :staleBefore) " +
            "ORDER BY o.nextAttemptAt ASC")
    List<OutboxEventEntity> findClaimableEvents(
            @Param("now") Instant now,
            @Param("staleBefore") Instant staleBefore,
            Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE OutboxEventEntity o " +
            "SET o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PROCESSING, " +
            "o.lockedAt = :now, " +
            "o.lockedBy = :workerId, " +
            "o.claimToken = :claimToken " +
            "WHERE o.id = :id " +
            "AND ((o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PENDING AND o.nextAttemptAt <= :now) " +
            "OR (o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PROCESSING AND o.lockedAt <= :staleBefore))")
    int claimEvent(
            @Param("id") UUID id,
            @Param("workerId") String workerId,
            @Param("claimToken") UUID claimToken,
            @Param("now") Instant now,
            @Param("staleBefore") Instant staleBefore);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE OutboxEventEntity o " +
            "SET o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PUBLISHED, " +
            "o.publishedAt = :publishedAt, " +
            "o.lockedAt = null, o.lockedBy = null, o.claimToken = null, o.lastError = null " +
            "WHERE o.id = :id AND o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PROCESSING " +
            "AND o.claimToken = :claimToken")
    int markPublishedIfClaimMatches(
            @Param("id") UUID id,
            @Param("claimToken") UUID claimToken,
            @Param("publishedAt") Instant publishedAt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE OutboxEventEntity o " +
            "SET o.status = :newStatus, " +
            "o.retryCount = :retryCount, " +
            "o.nextAttemptAt = :nextAttemptAt, " +
            "o.lastError = :lastError, " +
            "o.lockedAt = null, o.lockedBy = null, o.claimToken = null " +
            "WHERE o.id = :id AND o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PROCESSING " +
            "AND o.claimToken = :claimToken")
    int markFailedIfClaimMatches(
            @Param("id") UUID id,
            @Param("claimToken") UUID claimToken,
            @Param("newStatus") OutboxStatusEnum newStatus,
            @Param("retryCount") int retryCount,
            @Param("nextAttemptAt") Instant nextAttemptAt,
            @Param("lastError") String lastError);

    @Modifying
    @Query("DELETE FROM OutboxEventEntity o WHERE o.status = com.airbnb.airbnb.Enums.OutboxStatusEnum.PUBLISHED AND o.publishedAt < :cutoff")
    int deletePublishedBefore(@Param("cutoff") Instant cutoff);

    List<OutboxEventEntity> findByStatusOrderByUpdatedAtAsc(OutboxStatusEnum status, Pageable pageable);
}
