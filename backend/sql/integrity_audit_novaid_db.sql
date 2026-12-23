-- NOVAID Read-Only Data Integrity Audit Script (MySQL 8)
-- Safe to run against any NOVAID schema: executes SELECT-only diagnostics without altering data.

SELECT 'orphan_digital_items' AS check_name, COUNT(*) AS issue_count
FROM digital_items d
LEFT JOIN users u ON d.owner_id = u.id
WHERE u.id IS NULL;

SELECT 'orphan_recovery_requests_item' AS check_name, COUNT(*) AS issue_count
FROM recovery_requests r
LEFT JOIN digital_items d ON r.item_id = d.id
WHERE d.id IS NULL;

SELECT 'orphan_recovery_requests_owner' AS check_name, COUNT(*) AS issue_count
FROM recovery_requests r
LEFT JOIN users u ON r.owner_id = u.id
WHERE u.id IS NULL;

SELECT 'orphan_notifications' AS check_name, COUNT(*) AS issue_count
FROM notifications n
LEFT JOIN users u ON n.user_id = u.id
WHERE u.id IS NULL;

SELECT 'lost_mode_status_mismatch' AS check_name, COUNT(*) AS issue_count
FROM digital_items
WHERE (lost_mode_active = b'1' AND status <> 'LOST')
   OR (status = 'LOST' AND lost_mode_active = b'0');

SELECT 'read_notifications_missing_read_at' AS check_name, COUNT(*) AS issue_count
FROM notifications
WHERE is_read = b'1' AND read_at IS NULL;

SELECT 'duplicate_public_tokens' AS check_name, COUNT(*) AS issue_count
FROM (
    SELECT public_token
    FROM digital_items
    GROUP BY public_token
    HAVING COUNT(*) > 1
) dup_tokens;

SELECT 'duplicate_unique_item_codes' AS check_name, COUNT(*) AS issue_count
FROM (
    SELECT unique_item_code
    FROM digital_items
    GROUP BY unique_item_code
    HAVING COUNT(*) > 1
) dup_codes;
