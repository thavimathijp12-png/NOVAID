-- NOVAID MySQL 8 Migration: User Role & Active Status Index (Safe & Idempotent)
-- Adds composite index on (role, active) to accelerate admin dashboard status counts and user filtering.

SET @has_users_role_active_idx := (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'users'
      AND INDEX_NAME = 'idx_users_role_active'
);

SET @ddl_users_role_active_idx := IF(
    @has_users_role_active_idx = 0,
    'CREATE INDEX idx_users_role_active ON users (role, active)',
    'SELECT ''idx_users_role_active already exists'' AS migration_status'
);

PREPARE stmt_users_role_active_idx FROM @ddl_users_role_active_idx;
EXECUTE stmt_users_role_active_idx;
DEALLOCATE PREPARE stmt_users_role_active_idx;
