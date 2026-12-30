package com.airbnb.airbnb.Events;

import java.util.UUID;

public record OutboxDispatchEvent(UUID outboxEventId) {
}
