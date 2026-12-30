-- authDb (authService) — clean install & safe upgrade migration (MySQL 8+)
-- Check for duplicates BEFORE adding unique constraint on existing data:
-- SELECT email, COUNT(*) FROM `user` GROUP BY email HAVING COUNT(*) > 1;
-- SELECT id, role, COUNT(*) FROM user_role GROUP BY id, role HAVING COUNT(*) > 1;

SET @col_exists := (
  SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND INDEX_NAME = 'uk_user_email'
);
SET @sql := IF(@col_exists = 0, 'ALTER TABLE `user` ADD CONSTRAINT uk_user_email UNIQUE (email)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ur_exists := (
  SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_role' AND INDEX_NAME = 'uk_user_role_membership'
);
SET @sql := IF(@ur_exists = 0, 'ALTER TABLE user_role ADD CONSTRAINT uk_user_role_membership UNIQUE (id, role)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
