-- catalogueDb (catalogueService) — clean install & safe idempotent upgrade migration (MySQL 8+)
-- Safe to run on empty schemas or existing pre-migration databases. Preserves all rows and pending outbox events.

CREATE TABLE IF NOT EXISTS property (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    host_id BINARY(16) NULL,
    property_type VARCHAR(64) NULL,
    property_name VARCHAR(255) NULL,
    licence_num VARCHAR(255) NULL,
    licence_expiry_date DATE NULL,
    property_description TEXT NULL,
    check_in_time TIME NULL,
    check_out_time TIME NULL,
    thumbnail_imageurl VARCHAR(500) NULL,
    thumbnail_image_public_id VARCHAR(255) NULL,
    licence_image_url VARCHAR(500) NULL,
    licence_image_public_id VARCHAR(255) NULL,
    avg_rating DOUBLE NOT NULL DEFAULT 0,
    property_status VARCHAR(32) NULL,
    property_verification_status VARCHAR(32) NULL,
    data_version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS room (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    property_id BINARY(16) NULL,
    room_type VARCHAR(64) NULL,
    max_adults INT NOT NULL DEFAULT 0,
    max_children INT NOT NULL DEFAULT 0,
    max_infants INT NOT NULL DEFAULT 0,
    no_of_bedrooms INT NOT NULL DEFAULT 0,
    no_of_bathrooms INT NOT NULL DEFAULT 0,
    room_description TEXT NULL,
    no_of_rooms INT NOT NULL DEFAULT 0,
    price_per_night DOUBLE NOT NULL DEFAULT 0,
    room_thumbnail_imageurl VARCHAR(500) NULL,
    room_thumbnail_image_public_id VARCHAR(255) NULL,
    room_verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    active_status_enums VARCHAR(32) NULL,
    room_version BIGINT NOT NULL DEFAULT 0,
    confirmed_stock INT NULL,
    requested_stock INT NULL,
    pending_stock_version BIGINT NULL,
    confirmed_stock_version BIGINT NULL,
    stock_sync_status VARCHAR(32) NOT NULL DEFAULT 'SYNCED',
    last_stock_error VARCHAR(500) NULL,
    CONSTRAINT uk_room_property_type UNIQUE (property_id, room_type)
);

CREATE TABLE IF NOT EXISTS registration_step_status_entity (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    registration_type VARCHAR(32) NOT NULL,
    registration_id BINARY(16) NOT NULL,
    registration_step VARCHAR(64) NOT NULL,
    classifier_id BINARY(16) NOT NULL,
    registration_step_status_enum VARCHAR(32) NOT NULL,
    CONSTRAINT uk_reg_step UNIQUE (registration_type, registration_id, registration_step, classifier_id)
);

CREATE TABLE IF NOT EXISTS outbox_events (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NOT NULL,
    updated_at DATE NOT NULL,
    event_id BINARY(16) NULL,
    aggregate_id BINARY(16) NULL,
    aggregate_version BIGINT NULL,
    topic VARCHAR(255) NOT NULL,
    message_key VARCHAR(255) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(1000) NULL,
    next_attempt_at DATETIME(6) NOT NULL,
    locked_at DATETIME(6) NULL,
    locked_by VARCHAR(255) NULL,
    claim_token BINARY(16) NULL,
    published_at DATETIME(6) NULL,
    CONSTRAINT uk_outbox_event_id UNIQUE (event_id),
    INDEX idx_outbox_status_next_attempt (status, next_attempt_at),
    INDEX idx_outbox_status_locked_at (status, locked_at),
    INDEX idx_outbox_published_at (published_at)
);

CREATE TABLE IF NOT EXISTS processed_kafka_events (
    event_id BINARY(16) NOT NULL PRIMARY KEY,
    topic VARCHAR(255) NOT NULL,
    processed_at DATETIME(6) NOT NULL
);

DROP PROCEDURE IF EXISTS upgrade_catalogue_schema;
DELIMITER //
CREATE PROCEDURE upgrade_catalogue_schema()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'event_id') THEN
    ALTER TABLE outbox_events ADD COLUMN event_id BINARY(16) NULL;
  END IF;
  UPDATE outbox_events SET event_id = UUID_TO_BIN(UUID()) WHERE event_id IS NULL;
  ALTER TABLE outbox_events MODIFY COLUMN event_id BINARY(16) NOT NULL;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'aggregate_id') THEN
    ALTER TABLE outbox_events ADD COLUMN aggregate_id BINARY(16) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'aggregate_version') THEN
    ALTER TABLE outbox_events ADD COLUMN aggregate_version BIGINT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'locked_at') THEN
    ALTER TABLE outbox_events ADD COLUMN locked_at DATETIME(6) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'locked_by') THEN
    ALTER TABLE outbox_events ADD COLUMN locked_by VARCHAR(255) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'claim_token') THEN
    ALTER TABLE outbox_events ADD COLUMN claim_token BINARY(16) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND COLUMN_NAME = 'published_at') THEN
    ALTER TABLE outbox_events ADD COLUMN published_at DATETIME(6) NULL;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND INDEX_NAME = 'uk_outbox_event_id') THEN
    ALTER TABLE outbox_events ADD CONSTRAINT uk_outbox_event_id UNIQUE (event_id);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND INDEX_NAME = 'idx_outbox_status_next_attempt') THEN
    CREATE INDEX idx_outbox_status_next_attempt ON outbox_events (status, next_attempt_at);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND INDEX_NAME = 'idx_outbox_status_locked_at') THEN
    CREATE INDEX idx_outbox_status_locked_at ON outbox_events (status, locked_at);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'outbox_events' AND INDEX_NAME = 'idx_outbox_published_at') THEN
    CREATE INDEX idx_outbox_published_at ON outbox_events (published_at);
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'property' AND COLUMN_NAME = 'data_version') THEN
    ALTER TABLE property ADD COLUMN data_version BIGINT NOT NULL DEFAULT 0;
  END IF;
  UPDATE property SET data_version = 0 WHERE data_version IS NULL;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'room_version') THEN
    ALTER TABLE room ADD COLUMN room_version BIGINT NOT NULL DEFAULT 0;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'confirmed_stock') THEN
    ALTER TABLE room ADD COLUMN confirmed_stock INT NULL;
  END IF;
  UPDATE room SET confirmed_stock = no_of_rooms WHERE confirmed_stock IS NULL;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'requested_stock') THEN
    ALTER TABLE room ADD COLUMN requested_stock INT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'pending_stock_version') THEN
    ALTER TABLE room ADD COLUMN pending_stock_version BIGINT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'confirmed_stock_version') THEN
    ALTER TABLE room ADD COLUMN confirmed_stock_version BIGINT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'stock_sync_status') THEN
    ALTER TABLE room ADD COLUMN stock_sync_status VARCHAR(32) NOT NULL DEFAULT 'SYNCED';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND COLUMN_NAME = 'last_stock_error') THEN
    ALTER TABLE room ADD COLUMN last_stock_error VARCHAR(500) NULL;
  END IF;

  -- Check duplicates manually before enforcing:
  -- SELECT property_id, room_type, COUNT(*) FROM room GROUP BY property_id, room_type HAVING COUNT(*) > 1;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room' AND INDEX_NAME = 'uk_room_property_type') THEN
    ALTER TABLE room ADD CONSTRAINT uk_room_property_type UNIQUE (property_id, room_type);
  END IF;

  -- SELECT registration_type, registration_id, registration_step, classifier_id, COUNT(*)
  -- FROM registration_step_status_entity GROUP BY registration_type, registration_id, registration_step, classifier_id HAVING COUNT(*) > 1;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'registration_step_status_entity' AND INDEX_NAME = 'uk_reg_step') THEN
    ALTER TABLE registration_step_status_entity ADD CONSTRAINT uk_reg_step UNIQUE (registration_type, registration_id, registration_step, classifier_id);
  END IF;
END //
DELIMITER ;

CALL upgrade_catalogue_schema();
DROP PROCEDURE IF EXISTS upgrade_catalogue_schema;
