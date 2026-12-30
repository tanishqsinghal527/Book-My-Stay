-- bookingDb (bookingService) — clean install & safe idempotent upgrade migration (MySQL 8+)
-- Safe to run on empty schemas or existing pre-migration databases. Preserves all rows.

CREATE TABLE IF NOT EXISTS booking (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    guest_id BINARY(16) NULL,
    host_id BINARY(16) NULL,
    property_id BINARY(16) NULL,
    booking_status VARCHAR(32) NULL,
    total_no_of_rooms INT NOT NULL DEFAULT 0,
    total_payable_amount DOUBLE NOT NULL DEFAULT 0,
    convenience_fee DOUBLE NOT NULL DEFAULT 0,
    razor_pay_order_id VARCHAR(255) NULL,
    razor_pay_payment_id VARCHAR(255) NULL,
    reserved_until DATETIME(6) NULL,
    idempotency_key VARCHAR(128) NULL,
    request_fingerprint VARCHAR(64) NULL,
    CONSTRAINT uk_booking_guest_idempotency UNIQUE (guest_id, idempotency_key)
);

CREATE TABLE IF NOT EXISTS booking_rooms (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    booking_id BINARY(16) NULL,
    room_id BINARY(16) NULL,
    property_name VARCHAR(255) NULL,
    state VARCHAR(255) NULL,
    city VARCHAR(255) NULL,
    room_thumbnail_image VARCHAR(500) NULL,
    room_type VARCHAR(64) NULL,
    check_in_date DATE NULL,
    check_out_date DATE NULL,
    check_in_time TIME NULL,
    check_out_time TIME NULL,
    no_of_rooms INT NOT NULL DEFAULT 0,
    no_of_adults INT NOT NULL DEFAULT 0,
    no_of_children INT NOT NULL DEFAULT 0,
    no_of_infants INT NOT NULL DEFAULT 0,
    guest_name VARCHAR(255) NULL,
    guest_contact_number VARCHAR(64) NULL,
    guest_email_id VARCHAR(255) NULL,
    price_per_night DOUBLE NOT NULL DEFAULT 0,
    gst DOUBLE NOT NULL DEFAULT 0,
    stay_status VARCHAR(32) NULL,
    line_accommodation_amount DECIMAL(14,2) NULL,
    line_gst_amount DECIMAL(14,2) NULL,
    line_total_amount DECIMAL(14,2) NULL
);

CREATE TABLE IF NOT EXISTS available_rooms (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    room_id BINARY(16) NOT NULL,
    total_no_of_rooms INT NOT NULL DEFAULT 0,
    active_status VARCHAR(32) NULL,
    last_applied_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_available_rooms_room_id UNIQUE (room_id)
);

CREATE TABLE IF NOT EXISTS availability (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    room_id BINARY(16) NOT NULL,
    date DATE NOT NULL,
    no_of_rooms_left INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_availability_room_date UNIQUE (room_id, date)
);

CREATE TABLE IF NOT EXISTS processed_room_events (
    event_id BINARY(16) NOT NULL PRIMARY KEY,
    room_id BINARY(16) NULL,
    processed_at DATETIME(6) NOT NULL
);

CREATE TABLE IF NOT EXISTS room_inventory_tombstones (
    room_id BINARY(16) NOT NULL PRIMARY KEY,
    last_version BIGINT NOT NULL DEFAULT 0,
    deleted BIT(1) NOT NULL DEFAULT b'1',
    deleted_at DATETIME(6) NULL
);

CREATE TABLE IF NOT EXISTS payment_attempts (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NOT NULL,
    updated_at DATE NOT NULL,
    booking_id BINARY(16) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    razorpay_order_id VARCHAR(128) NULL UNIQUE,
    razorpay_payment_id VARCHAR(128) NULL,
    amount_in_paise BIGINT NOT NULL,
    currency VARCHAR(8) NOT NULL,
    status VARCHAR(40) NOT NULL,
    claim_token BINARY(16) NULL,
    locked_at DATETIME(6) NULL,
    last_error VARCHAR(500) NULL
);

CREATE TABLE IF NOT EXISTS refund_records (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NOT NULL,
    updated_at DATE NOT NULL,
    booking_id BINARY(16) NOT NULL,
    booking_room_id BINARY(16) NOT NULL,
    payment_id VARCHAR(128) NULL,
    idempotency_key VARCHAR(160) NOT NULL UNIQUE,
    refund_amount DECIMAL(14,2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    provider_refund_id VARCHAR(128) NULL,
    claim_token BINARY(16) NULL,
    locked_at DATETIME(6) NULL,
    next_attempt_at DATETIME(6) NULL,
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 5,
    last_error VARCHAR(500) NULL
);

CREATE TABLE IF NOT EXISTS inventory_repair_tasks (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NOT NULL,
    updated_at DATE NOT NULL,
    booking_id BINARY(16) NULL,
    room_id BINARY(16) NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    expected_nights BIGINT NOT NULL,
    updated_nights BIGINT NOT NULL,
    quantity INT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    resolved BIT(1) NOT NULL DEFAULT b'0'
);

DROP PROCEDURE IF EXISTS upgrade_booking_schema;
DELIMITER //
CREATE PROCEDURE upgrade_booking_schema()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking' AND COLUMN_NAME = 'reserved_until') THEN
    ALTER TABLE booking ADD COLUMN reserved_until DATETIME(6) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking' AND COLUMN_NAME = 'idempotency_key') THEN
    ALTER TABLE booking ADD COLUMN idempotency_key VARCHAR(128) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking' AND COLUMN_NAME = 'request_fingerprint') THEN
    ALTER TABLE booking ADD COLUMN request_fingerprint VARCHAR(64) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking' AND INDEX_NAME = 'uk_booking_guest_idempotency') THEN
    ALTER TABLE booking ADD CONSTRAINT uk_booking_guest_idempotency UNIQUE (guest_id, idempotency_key);
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'available_rooms' AND COLUMN_NAME = 'last_applied_version') THEN
    ALTER TABLE available_rooms ADD COLUMN last_applied_version BIGINT NOT NULL DEFAULT 0;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'available_rooms' AND INDEX_NAME = 'uk_available_rooms_room_id') THEN
    ALTER TABLE available_rooms ADD CONSTRAINT uk_available_rooms_room_id UNIQUE (room_id);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'availability' AND INDEX_NAME = 'uk_availability_room_date') THEN
    ALTER TABLE availability ADD CONSTRAINT uk_availability_room_date UNIQUE (room_id, date);
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking_rooms' AND COLUMN_NAME = 'line_accommodation_amount') THEN
    ALTER TABLE booking_rooms ADD COLUMN line_accommodation_amount DECIMAL(14,2) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking_rooms' AND COLUMN_NAME = 'line_gst_amount') THEN
    ALTER TABLE booking_rooms ADD COLUMN line_gst_amount DECIMAL(14,2) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'booking_rooms' AND COLUMN_NAME = 'line_total_amount') THEN
    ALTER TABLE booking_rooms ADD COLUMN line_total_amount DECIMAL(14,2) NULL;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'room_inventory_tombstones' AND COLUMN_NAME = 'deleted') THEN
    ALTER TABLE room_inventory_tombstones ADD COLUMN deleted BIT(1) NOT NULL DEFAULT b'1';
  END IF;
  ALTER TABLE room_inventory_tombstones MODIFY COLUMN deleted_at DATETIME(6) NULL;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payment_attempts' AND COLUMN_NAME = 'claim_token') THEN
    ALTER TABLE payment_attempts ADD COLUMN claim_token BINARY(16) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payment_attempts' AND COLUMN_NAME = 'locked_at') THEN
    ALTER TABLE payment_attempts ADD COLUMN locked_at DATETIME(6) NULL;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'refund_records' AND COLUMN_NAME = 'claim_token') THEN
    ALTER TABLE refund_records ADD COLUMN claim_token BINARY(16) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'refund_records' AND COLUMN_NAME = 'locked_at') THEN
    ALTER TABLE refund_records ADD COLUMN locked_at DATETIME(6) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'refund_records' AND COLUMN_NAME = 'next_attempt_at') THEN
    ALTER TABLE refund_records ADD COLUMN next_attempt_at DATETIME(6) NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'refund_records' AND COLUMN_NAME = 'retry_count') THEN
    ALTER TABLE refund_records ADD COLUMN retry_count INT NOT NULL DEFAULT 0;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'refund_records' AND COLUMN_NAME = 'max_retries') THEN
    ALTER TABLE refund_records ADD COLUMN max_retries INT NOT NULL DEFAULT 5;
  END IF;
END //
DELIMITER ;

CALL upgrade_booking_schema();
DROP PROCEDURE IF EXISTS upgrade_booking_schema;

-- Reproducible read view matching BookingViewEntity @Table(name = "booking_view") (B13, B15)
-- NOTE: Before running on an existing schema, verify no physical table named booking_view exists.
CREATE OR REPLACE VIEW booking_view AS
SELECT
    br.id                       AS id,
    b.id                        AS booking_id,
    br.id                       AS booking_room_id,
    b.guest_id                  AS user_id,
    b.host_id                   AS host_id,
    b.property_id               AS property_id,
    br.room_id                  AS room_id,
    br.stay_status              AS stay_status,
    br.property_name            AS property_name,
    br.state                    AS state,
    br.city                     AS city,
    br.room_thumbnail_image     AS room_thumbnail_image,
    br.room_type                AS room_type,
    br.check_in_date            AS check_in_date,
    br.check_out_date           AS check_out_date,
    br.check_in_time            AS check_in_time,
    br.check_out_time           AS check_out_time,
    br.no_of_rooms              AS no_of_rooms,
    br.no_of_infants            AS no_of_infants,
    br.no_of_adults             AS no_of_adults,
    br.no_of_children           AS no_of_children,
    br.guest_name               AS guest_name,
    br.guest_contact_number     AS guest_contact_number,
    br.guest_email_id           AS guest_email_id,
    br.price_per_night          AS price_per_night,
    br.gst                      AS gst_percentage,
    b.convenience_fee           AS convenience_fee,
    br.line_accommodation_amount AS line_accommodation_amount,
    br.line_gst_amount          AS line_gst_amount,
    br.line_total_amount        AS line_total_amount
FROM booking_rooms br
JOIN booking b ON b.id = br.booking_id;
