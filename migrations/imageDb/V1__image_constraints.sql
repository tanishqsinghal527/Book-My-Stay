-- imageDb (ImageService) — clean install & safe upgrade migration (MySQL 8+)

DELIMITER //
CREATE PROCEDURE upgrade_image_schema()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'image_entity' AND COLUMN_NAME = 'status') THEN
    ALTER TABLE image_entity ADD COLUMN status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE';
  END IF;

  -- Check duplicates before enforcing:
  -- SELECT public_id, COUNT(*) FROM image_entity GROUP BY public_id HAVING COUNT(*) > 1;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'image_entity' AND INDEX_NAME = 'uk_image_public_id') THEN
    ALTER TABLE image_entity ADD CONSTRAINT uk_image_public_id UNIQUE (public_id);
  END IF;

  -- SELECT file_hash, upload_id, upload_type, COUNT(*) FROM image_entity GROUP BY file_hash, upload_id, upload_type HAVING COUNT(*) > 1;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'image_entity' AND INDEX_NAME = 'uk_image_hash_upload_type') THEN
    ALTER TABLE image_entity ADD CONSTRAINT uk_image_hash_upload_type UNIQUE (file_hash, upload_id, upload_type);
  END IF;
END //
DELIMITER ;

CALL upgrade_image_schema();
DROP PROCEDURE IF EXISTS upgrade_image_schema;
