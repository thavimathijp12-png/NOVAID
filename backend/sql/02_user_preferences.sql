-- NOVAID MySQL 8 Idempotent Migration: User Privacy & Notification Preferences
-- Safe to run repeatedly on existing databases (including novaid_db) without losing data.

SET @db_name = DATABASE();

SET @sql_email = IF(
    (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
     WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'users' AND COLUMN_NAME = 'email_notifications') = 0,
    'ALTER TABLE users ADD COLUMN email_notifications BIT(1) NOT NULL DEFAULT b''1''',
    'SELECT ''email_notifications column already exists'' AS migration_status'
);
PREPARE stmt_email FROM @sql_email;
EXECUTE stmt_email;
DEALLOCATE PREPARE stmt_email;

SET @sql_recovery = IF(
    (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
     WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'users' AND COLUMN_NAME = 'recovery_alerts') = 0,
    'ALTER TABLE users ADD COLUMN recovery_alerts BIT(1) NOT NULL DEFAULT b''1''',
    'SELECT ''recovery_alerts column already exists'' AS migration_status'
);
PREPARE stmt_recovery FROM @sql_recovery;
EXECUTE stmt_recovery;
DEALLOCATE PREPARE stmt_recovery;

SET @sql_privacy = IF(
    (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
     WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'users' AND COLUMN_NAME = 'privacy_mask_contact') = 0,
    'ALTER TABLE users ADD COLUMN privacy_mask_contact BIT(1) NOT NULL DEFAULT b''1''',
    'SELECT ''privacy_mask_contact column already exists'' AS migration_status'
);
PREPARE stmt_privacy FROM @sql_privacy;
EXECUTE stmt_privacy;
DEALLOCATE PREPARE stmt_privacy;
