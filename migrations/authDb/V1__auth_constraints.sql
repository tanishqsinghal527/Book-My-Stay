-- authDb (authService) — clean install & safe idempotent upgrade migration (MySQL 8+)
-- Safe to run on empty schemas or existing pre-migration databases. Preserves all rows.

CREATE TABLE IF NOT EXISTS `user` (
    id BINARY(16) NOT NULL PRIMARY KEY,
    created_at DATE NULL,
    updated_at DATE NULL,
    first_name VARCHAR(255) NULL,
    last_name VARCHAR(255) NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    CONSTRAINT uk_user_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS user_role (
    id BINARY(16) NOT NULL,
    role VARCHAR(64) NOT NULL,
    CONSTRAINT uk_user_role_membership UNIQUE (id, role),
    CONSTRAINT fk_user_role_user FOREIGN KEY (id) REFERENCES `user` (id)
);

-- Pre-check duplicates BEFORE enforcing constraints on existing data:
-- SELECT email, COUNT(*) FROM `user` GROUP BY email HAVING COUNT(*) > 1;
-- SELECT id, role, COUNT(*) FROM user_role GROUP BY id, role HAVING COUNT(*) > 1;

DROP PROCEDURE IF EXISTS upgrade_auth_schema;
DELIMITER //
CREATE PROCEDURE upgrade_auth_schema()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND INDEX_NAME = 'uk_user_email') THEN
    ALTER TABLE `user` ADD CONSTRAINT uk_user_email UNIQUE (email);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_role' AND INDEX_NAME = 'uk_user_role_membership') THEN
    ALTER TABLE user_role ADD CONSTRAINT uk_user_role_membership UNIQUE (id, role);
  END IF;
END //
DELIMITER ;

CALL upgrade_auth_schema();
DROP PROCEDURE IF EXISTS upgrade_auth_schema;
