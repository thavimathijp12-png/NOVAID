-- NOVAID MySQL 8 Migration: Notification Read Cleanup Composite Index (Safe & Idempotent)
-- Adds composite index on (user_id, is_read, read_at) to accelerate read-notification cleanup and archival queries.

SET @has_notifications_read_at_idx := (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'notifications'
      AND INDEX_NAME = 'idx_notifications_user_read_at'
);

SET @ddl_notifications_read_at_idx := IF(
    @has_notifications_read_at_idx = 0,
    'CREATE INDEX idx_notifications_user_read_at ON notifications (user_id, is_read, read_at)',
    'SELECT ''idx_notifications_user_read_at already exists'' AS migration_status'
);

PREPARE stmt_notifications_read_at_idx FROM @ddl_notifications_read_at_idx;
EXECUTE stmt_notifications_read_at_idx;
DEALLOCATE PREPARE stmt_notifications_read_at_idx;
