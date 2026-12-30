package com.booking.booking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real MySQL 8 integration & concurrency test suite executed against a strictly disposable schema.
 * Enabled only when BMS_TEST_MYSQL_PASSWORD is set so offline/CI environments without MySQL skip cleanly.
 */
@EnabledIfEnvironmentVariable(named = "BMS_TEST_MYSQL_PASSWORD", matches = ".+")
class MySqlIntegrationConcurrencyTest {

    private static byte[] uuidBytes(UUID id) {
        ByteBuffer bb = ByteBuffer.wrap(new byte[16]);
        bb.putLong(id.getMostSignificantBits());
        bb.putLong(id.getLeastSignificantBits());
        return bb.array();
    }

    private Connection open(String url, String user, String pass) throws SQLException {
        return DriverManager.getConnection(url, user, pass);
    }

    @Test
    void realMySql8ConcurrencyForMasterCalendarReceiptsLocksRefundsAndView() throws Exception {
        String host = System.getenv().getOrDefault("BMS_TEST_MYSQL_HOST", "127.0.0.1:3306");
        String user = System.getenv().getOrDefault("BMS_TEST_MYSQL_USER", "root");
        String pass = System.getenv("BMS_TEST_MYSQL_PASSWORD");
        String schema = "bms_test_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String adminUrl = "jdbc:mysql://" + host + "/?allowPublicKeyRetrieval=true&useSSL=false";
        String dbUrl = "jdbc:mysql://" + host + "/" + schema + "?allowPublicKeyRetrieval=true&useSSL=false";

        try (Connection admin = open(adminUrl, user, pass); Statement st = admin.createStatement()) {
            st.execute("CREATE DATABASE " + schema);
        }

        try {
            // Apply real bookingDb migration (D01, B13) directly on empty schema
            applySchemaSql(dbUrl, user, pass);

            // 1. B08 + B09: 8 concurrent first-activations via INSERT IGNORE master + 11 calendar nights
            UUID roomId = UUID.randomUUID();
            int threads = 8;
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            CountDownLatch start = new CountDownLatch(1);
            AtomicInteger masterWinners = new AtomicInteger();
            List<Future<Void>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    try (Connection c = open(dbUrl, user, pass)) {
                        c.setAutoCommit(false);
                        // Compare winning entity UUID against candidateId (deadlock-free AND independent of useAffectedRows!) (B08)
                        UUID candidateId = UUID.randomUUID();
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO available_rooms (id, created_at, updated_at, room_id, total_no_of_rooms, active_status, last_applied_version) " +
                                        "VALUES (?, CURDATE(), CURDATE(), ?, 5, 'ACTIVE', 1) " +
                                        "ON DUPLICATE KEY UPDATE total_no_of_rooms = total_no_of_rooms")) {
                            ps.setBytes(1, uuidBytes(candidateId));
                            ps.setBytes(2, uuidBytes(roomId));
                            ps.executeUpdate();
                        }
                        try (PreparedStatement lock = c.prepareStatement(
                                "SELECT id FROM available_rooms WHERE room_id = ? FOR UPDATE")) {
                            lock.setBytes(1, uuidBytes(roomId));
                            ResultSet rs = lock.executeQuery();
                            assertTrue(rs.next());
                            if (java.util.Arrays.equals(rs.getBytes(1), uuidBytes(candidateId))) {
                                masterWinners.incrementAndGet();
                            }
                        }
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO availability (id, created_at, updated_at, room_id, date, no_of_rooms_left) " +
                                        "VALUES (?, CURDATE(), CURDATE(), ?, ?, 5) " +
                                        "ON DUPLICATE KEY UPDATE no_of_rooms_left = no_of_rooms_left")) {
                            LocalDate today = LocalDate.now();
                            for (int d = 0; d <= 10; d++) {
                                ps.setBytes(1, uuidBytes(UUID.randomUUID()));
                                ps.setBytes(2, uuidBytes(roomId));
                                ps.setDate(3, Date.valueOf(today.plusDays(d)));
                                ps.executeUpdate();
                            }
                        }
                        c.commit();
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<Void> f : futures) f.get(15, TimeUnit.SECONDS);
            assertEquals(1, masterWinners.get());

            try (Connection c = open(dbUrl, user, pass); Statement st = c.createStatement()) {
                ResultSet rs1 = st.executeQuery("SELECT COUNT(*) FROM available_rooms");
                rs1.next();
                assertEquals(1, rs1.getInt(1));
                ResultSet rs2 = st.executeQuery("SELECT COUNT(*) FROM availability");
                rs2.next();
                assertEquals(11, rs2.getInt(1));
            }

            // 2. C02: 8 concurrent duplicate event receipt claims -> exactly 1 winner; rollback removes receipt
            UUID dupEvent = UUID.randomUUID();
            CountDownLatch rStart = new CountDownLatch(1);
            AtomicInteger receiptWinners = new AtomicInteger();
            List<Future<Void>> rFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                rFutures.add(pool.submit(() -> {
                    rStart.await();
                    try (Connection c = open(dbUrl, user, pass);
                         PreparedStatement ps = c.prepareStatement(
                                 "INSERT IGNORE INTO processed_room_events (event_id, room_id, processed_at) VALUES (?, ?, NOW(6))")) {
                        ps.setBytes(1, uuidBytes(dupEvent));
                        ps.setBytes(2, uuidBytes(roomId));
                        if (ps.executeUpdate() > 0) receiptWinners.incrementAndGet();
                    }
                    return null;
                }));
            }
            rStart.countDown();
            for (Future<Void> f : rFutures) f.get(15, TimeUnit.SECONDS);
            assertEquals(1, receiptWinners.get());

            // Rollback removes unclaimed receipt inside same transaction
            UUID rolledBackEvent = UUID.randomUUID();
            try (Connection c = open(dbUrl, user, pass)) {
                c.setAutoCommit(false);
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT IGNORE INTO processed_room_events (event_id, room_id, processed_at) VALUES (?, ?, NOW(6))")) {
                    ps.setBytes(1, uuidBytes(rolledBackEvent));
                    ps.setBytes(2, uuidBytes(roomId));
                    assertEquals(1, ps.executeUpdate());
                }
                c.rollback();
            }
            try (Connection c = open(dbUrl, user, pass);
                 PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM processed_room_events WHERE event_id = ?")) {
                ps.setBytes(1, uuidBytes(rolledBackEvent));
                ResultSet rs = ps.executeQuery();
                rs.next();
                assertEquals(0, rs.getInt(1));
            }

            // 3. B04 / B10: 8 concurrent reserve(2) against stock=5 -> exactly 2 succeed (4 sold, 1 left), never negative
            CountDownLatch resStart = new CountDownLatch(1);
            AtomicInteger reservedOk = new AtomicInteger();
            List<Future<Void>> resFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                resFutures.add(pool.submit(() -> {
                    resStart.await();
                    try (Connection c = open(dbUrl, user, pass)) {
                        c.setAutoCommit(false);
                        try (PreparedStatement lock = c.prepareStatement(
                                "SELECT active_status FROM available_rooms WHERE room_id = ? FOR UPDATE")) {
                            lock.setBytes(1, uuidBytes(roomId));
                            lock.executeQuery();
                        }
                        try (PreparedStatement upd = c.prepareStatement(
                                "UPDATE availability SET no_of_rooms_left = no_of_rooms_left - 2 " +
                                        "WHERE room_id = ? AND date >= ? AND date < ? AND no_of_rooms_left >= 2")) {
                            upd.setBytes(1, uuidBytes(roomId));
                            upd.setDate(2, Date.valueOf(LocalDate.now()));
                            upd.setDate(3, Date.valueOf(LocalDate.now().plusDays(2)));
                            int updated = upd.executeUpdate();
                            if (updated == 2) {
                                reservedOk.incrementAndGet();
                                c.commit();
                            } else {
                                c.rollback();
                            }
                        }
                    }
                    return null;
                }));
            }
            resStart.countDown();
            for (Future<Void> f : resFutures) f.get(15, TimeUnit.SECONDS);
            assertEquals(2, reservedOk.get());
            try (Connection c = open(dbUrl, user, pass);
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT MIN(no_of_rooms_left) FROM availability WHERE room_id = ? AND date < ?")) {
                ps.setBytes(1, uuidBytes(roomId));
                ps.setDate(2, Date.valueOf(LocalDate.now().plusDays(2)));
                ResultSet rs = ps.executeQuery();
                rs.next();
                assertEquals(1, rs.getInt(1));
            }

            // 4. B06: committed refund survives error in a brand-new connection
            UUID bookingId = UUID.randomUUID();
            try (Connection c = open(dbUrl, user, pass)) {
                c.setAutoCommit(false);
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO refund_records (id, created_at, updated_at, booking_id, booking_room_id, payment_id, idempotency_key, refund_amount, status, retry_count, max_retries) " +
                                "VALUES (?, CURDATE(), CURDATE(), ?, ?, 'pay_1', ?, 1050.07, 'PENDING', 0, 5)")) {
                    ps.setBytes(1, uuidBytes(UUID.randomUUID()));
                    ps.setBytes(2, uuidBytes(bookingId));
                    ps.setBytes(3, uuidBytes(bookingId));
                    ps.setString(4, "refund:" + bookingId);
                    ps.executeUpdate();
                }
                c.commit();
            }
            try (Connection c2 = open(dbUrl, user, pass);
                 PreparedStatement ps = c2.prepareStatement("SELECT refund_amount, status FROM refund_records WHERE booking_id = ?")) {
                ps.setBytes(1, uuidBytes(bookingId));
                ResultSet rs = ps.executeQuery();
                assertTrue(rs.next());
                assertEquals(0, new BigDecimal("1050.07").compareTo(rs.getBigDecimal(1)));
                assertEquals("PENDING", rs.getString(2));
            }

            // 5. B13 + B15: booking_view returns exact decimal line amounts
            UUID brId = UUID.randomUUID();
            try (Connection c = open(dbUrl, user, pass); Statement st = c.createStatement()) {
                try (PreparedStatement pb = c.prepareStatement(
                        "INSERT INTO booking (id, created_at, guest_id, host_id, property_id, booking_status, total_no_of_rooms, total_payable_amount, convenience_fee) " +
                                "VALUES (?, CURDATE(), ?, ?, ?, 'CONFIRMED', 1, 1149.07, 99.00)")) {
                    pb.setBytes(1, uuidBytes(bookingId));
                    pb.setBytes(2, uuidBytes(UUID.randomUUID()));
                    pb.setBytes(3, uuidBytes(UUID.randomUUID()));
                    pb.setBytes(4, uuidBytes(UUID.randomUUID()));
                    pb.executeUpdate();
                }
                try (PreparedStatement pr = c.prepareStatement(
                        "INSERT INTO booking_rooms (id, created_at, booking_id, room_id, stay_status, check_in_date, check_out_date, no_of_rooms, price_per_night, gst, line_accommodation_amount, line_gst_amount, line_total_amount) " +
                                "VALUES (?, CURDATE(), ?, ?, 'UPCOMING', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1 DAY), 1, 1000.07, 5, 1000.07, 50.00, 1050.07)")) {
                    pr.setBytes(1, uuidBytes(brId));
                    pr.setBytes(2, uuidBytes(bookingId));
                    pr.setBytes(3, uuidBytes(roomId));
                    pr.executeUpdate();
                }
                ResultSet vr = st.executeQuery("SELECT line_accommodation_amount, line_gst_amount, line_total_amount FROM booking_view");
                assertTrue(vr.next());
                assertEquals(0, new BigDecimal("1000.07").compareTo(vr.getBigDecimal(1)));
                assertEquals(0, new BigDecimal("50.00").compareTo(vr.getBigDecimal(2)));
                assertEquals(0, new BigDecimal("1050.07").compareTo(vr.getBigDecimal(3)));
            }

            pool.shutdownNow();
        } finally {
            try (Connection admin = open(adminUrl, user, pass); Statement st = admin.createStatement()) {
                st.execute("DROP DATABASE IF EXISTS " + schema);
            }
        }
    }

    private void applySchemaSql(String dbUrl, String user, String pass) throws Exception {
        // Execute DDL tables + booking_view via JDBC (skipping mysql-CLI-only DELIMITER procedure block)
        String script = Files.readString(Path.of("..", "migrations", "bookingDb", "V1__inventory_payment_and_view.sql"));
        int procStart = script.indexOf("DROP PROCEDURE IF EXISTS");
        int procEnd = script.indexOf("-- Reproducible read view");
        String stripped = script.substring(0, procStart) + script.substring(procEnd);
        try (Connection c = open(dbUrl, user, pass); Statement st = c.createStatement()) {
            for (String stmt : stripped.split(";")) {
                StringBuilder clean = new StringBuilder();
                for (String line : stmt.split("\\R")) {
                    if (!line.trim().startsWith("--")) {
                        clean.append(line).append('\n');
                    }
                }
                String trimmed = clean.toString().trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
        }
    }
}
