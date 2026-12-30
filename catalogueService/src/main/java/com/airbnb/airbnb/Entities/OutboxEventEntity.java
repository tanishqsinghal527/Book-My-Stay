package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.OutboxStatusEnum;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events", indexes = {
        @Index(name = "idx_outbox_status_next_attempt", columnList = "status, nextAttemptAt"),
        @Index(name = "idx_outbox_status_locked_at", columnList = "status, lockedAt"),
        @Index(name = "idx_outbox_published_at", columnList = "publishedAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class OutboxEventEntity extends BaseEntity {

    @Builder.Default
    @Column(nullable = false, unique = true)
    private UUID eventId = UUID.randomUUID();

    private UUID aggregateId;

    private Long aggregateVersion;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    private String messageKey;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatusEnum status = OutboxStatusEnum.PENDING;

    @Builder.Default
    @Column(nullable = false)
    private int retryCount = 0;

    @Column(length = 1000)
    private String lastError;

    @Builder.Default
    @Column(nullable = false)
    private Instant nextAttemptAt = Instant.now();

    private Instant lockedAt;

    private String lockedBy;

    private UUID claimToken;

    private Instant publishedAt;
}
