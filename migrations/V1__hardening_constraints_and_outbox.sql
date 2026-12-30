-- DEPRECATED: Superseded by per-database migrations under:
--   migrations/authDb/V1__auth_constraints.sql
--   migrations/catalogueDb/V1__outbox_and_constraints.sql
--   migrations/bookingDb/V1__inventory_payment_and_view.sql
--   migrations/imageDb/V1__image_constraints.sql
-- Do NOT execute this combined file directly; run the script for each database instead.
--
-- Safe non-destructive migrations for Book-My-Stay (MySQL 8+)
-- Execute per database ONLY after checking for pre-existing duplicate rows.

-- ============================================================
-- 1. userDb (authService)
-- ============================================================
-- Check duplicates first:
-- SELECT email, COUNT(*) FROM user GROUP BY email HAVING COUNT(*) > 1;
ALTER TABLE `user`
    ADD CONSTRAINT uk_user_email UNIQUE (email);

-- ============================================================
-- 2. catalogueDb (catalogueService)
-- ============================================================
ALTER TABLE property
    ADD COLUMN IF NOT EXISTS data_version BIGINT NOT NULL DEFAULT 0;

UPDATE property SET data_version = 0 WHERE data_version IS NULL;

-- Check duplicates before adding unique constraints:
-- SELECT property_id, room_type, COUNT(*) FROM room GROUP BY property_id, room_type HAVING COUNT(*) > 1;
ALTER TABLE room
    ADD CONSTRAINT uk_room_property_type UNIQUE (property_id, room_type);

-- SELECT registration_type, registration_id, registration_step, classifier_id, COUNT(*)
-- FROM registration_step_status_entity
-- GROUP BY registration_type, registration_id, registration_step, classifier_id HAVING COUNT(*) > 1;
ALTER TABLE registration_step_status_entity
    ADD CONSTRAINT uk_reg_step UNIQUE (registration_type, registration_id, registration_step, classifier_id);

CREATE TABLE IF NOT EXISTS outbox_events (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NOT NULL,
    updated_at DATE NOT NULL,
    event_id BINARY(16) NOT NULL UNIQUE,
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
    published_at DATETIME(6) NULL,
    INDEX idx_outbox_status_next_attempt (status, next_attempt_at),
    INDEX idx_outbox_status_locked_at (status, locked_at),
    INDEX idx_outbox_published_at (published_at)
);

CREATE TABLE IF NOT EXISTS processed_kafka_events (
    event_id BINARY(16) NOT NULL PRIMARY KEY,
    topic VARCHAR(255) NOT NULL,
    processed_at DATETIME(6) NOT NULL
);

-- ============================================================
-- 3. bookingDb (bookingService)
-- ============================================================
-- Check duplicates first:
-- SELECT room_id, COUNT(*) FROM available_rooms GROUP BY room_id HAVING COUNT(*) > 1;
ALTER TABLE available_rooms
    ADD CONSTRAINT uk_available_rooms_room_id UNIQUE (room_id);

-- SELECT room_id, date, COUNT(*) FROM availability GROUP BY room_id, date HAVING COUNT(*) > 1;
ALTER TABLE availability
    ADD CONSTRAINT uk_availability_room_date UNIQUE (room_id, date);

-- ============================================================
-- 4. imageDb (ImageService)
-- ============================================================
-- Check duplicates first:
-- SELECT public_id, COUNT(*) FROM image_entity GROUP BY public_id HAVING COUNT(*) > 1;
ALTER TABLE image_entity
    ADD CONSTRAINT uk_image_public_id UNIQUE (public_id);
