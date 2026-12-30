package com.airbnb.airbnb.Events;

import java.util.UUID;

public record PropertyCacheSyncEvent(UUID propertyId, boolean deleteOnly, boolean refreshFeed) {
}
