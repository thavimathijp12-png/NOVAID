-- NOVAID MySQL 8 Baseline Schema DDL
-- Matches JPA/Hibernate entities in com.novaid.entity without dropping or altering existing data.
-- Execute after creating the database via backend/sql/init_novaid_db.sql.

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    active BIT(1) NOT NULL,
    city VARCHAR(100) NULL,
    email VARCHAR(180) NOT NULL,
    email_notifications BIT(1) NOT NULL DEFAULT b'1',
    full_name VARCHAR(120) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NULL,
    privacy_mask_contact BIT(1) NOT NULL DEFAULT b'1',
    recovery_alerts BIT(1) NOT NULL DEFAULT b'1',
    role ENUM('ADMIN', 'USER') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY idx_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS digital_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    brand VARCHAR(80) NOT NULL,
    category ENUM(
        'BAGS',
        'CERTIFICATES',
        'DOCUMENTS',
        'LAPTOPS',
        'MOBILE_PHONES',
        'OTHER_PERSONAL_BELONGINGS',
        'WALLETS',
        'WATCHES'
    ) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    image_url MEDIUMTEXT NULL,
    lost_at DATETIME(6) NULL,
    lost_message VARCHAR(500) NULL,
    lost_mode_active BIT(1) NOT NULL,
    model VARCHAR(100) NOT NULL,
    name VARCHAR(120) NOT NULL,
    public_token VARCHAR(64) NOT NULL,
    show_public_description BIT(1) NOT NULL,
    status ENUM('ACTIVE', 'ARCHIVED', 'LOST', 'RECOVERED') NOT NULL,
    unique_item_code VARCHAR(32) NOT NULL,
    owner_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY idx_items_unique_code (unique_item_code),
    UNIQUE KEY idx_items_public_token (public_token),
    KEY idx_items_owner_id (owner_id),
    KEY idx_items_owner_status (owner_id, status),
    KEY idx_items_owner_category (owner_id, category),
    CONSTRAINT fk_digital_items_owner
        FOREIGN KEY (owner_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recovery_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    accepted_at DATETIME(6) NULL,
    finder_email VARCHAR(180) NOT NULL,
    finder_name VARCHAR(100) NOT NULL,
    finder_phone VARCHAR(60) NULL,
    found_location VARCHAR(200) NULL,
    message VARCHAR(2000) NOT NULL,
    owner_notes VARCHAR(1000) NULL,
    recovered_at DATETIME(6) NULL,
    rejected_at DATETIME(6) NULL,
    reviewed_at DATETIME(6) NULL,
    status ENUM('ACCEPTED', 'IN_PROGRESS', 'PENDING', 'RECOVERED', 'REJECTED') NOT NULL,
    submission_fingerprint VARCHAR(64) NOT NULL,
    submitted_public_token VARCHAR(64) NOT NULL,
    item_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_recovery_owner_id (owner_id),
    KEY idx_recovery_owner_status (owner_id, status),
    KEY idx_recovery_item_id (item_id),
    KEY idx_recovery_item_email_status (item_id, finder_email, status),
    KEY idx_recovery_item_fingerprint (item_id, submission_fingerprint, created_at),
    CONSTRAINT fk_recovery_requests_item
        FOREIGN KEY (item_id) REFERENCES digital_items (id),
    CONSTRAINT fk_recovery_requests_owner
        FOREIGN KEY (owner_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    is_read BIT(1) NOT NULL,
    read_at DATETIME(6) NULL,
    related_item_id BIGINT NULL,
    related_request_id BIGINT NULL,
    title VARCHAR(160) NOT NULL,
    type ENUM(
        'LOST_MODE',
        'RECOVERY_COMPLETED',
        'RECOVERY_REQUEST',
        'RECOVERY_STATUS',
        'SYSTEM'
    ) NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notifications_user_id (user_id),
    KEY idx_notifications_user_read (user_id, is_read),
    KEY idx_notifications_user_created (user_id, created_at),
    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS activity_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    action VARCHAR(80) NOT NULL,
    actor_email VARCHAR(180) NOT NULL,
    actor_user_id BIGINT NULL,
    detail VARCHAR(500) NOT NULL,
    target VARCHAR(120) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_activity_created_at (created_at),
    KEY idx_activity_action (action),
    KEY idx_activity_actor_email (actor_email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
