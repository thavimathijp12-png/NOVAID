# NOVAID Database Architecture & Operations Guide

NOVAID uses **MySQL 8.0+** (InnoDB, `utf8mb4` / `utf8mb4_unicode_ci`) in production and development, with H2 (`MODE=MySQL`) isolated exclusively for automated CI/Maven tests.

## Entity Relationship Model

```mermaid
erDiagram
    users ||--o{ digital_items : owns
    users ||--o{ recovery_requests : receives
    digital_items ||--o{ recovery_requests : "linked to"
    users ||--o{ notifications : receives

    users {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password
        varchar phone
        varchar city
        enum role "USER | ADMIN"
        bit active
        bit email_notifications
        bit recovery_alerts
        bit privacy_mask_contact
        datetime created_at
        datetime updated_at
    }

    digital_items {
        bigint id PK
        bigint owner_id FK
        varchar unique_item_code UK
        varchar public_token UK
        varchar name
        enum category
        varchar brand
        varchar model
        varchar description
        mediumtext image_url
        enum status "ACTIVE | LOST | RECOVERED | ARCHIVED"
        bit lost_mode_active
        datetime lost_at
        varchar lost_message
        bit show_public_description
    }

    recovery_requests {
        bigint id PK
        bigint item_id FK
        bigint owner_id FK
        varchar submitted_public_token
        varchar finder_name
        varchar finder_email
        varchar finder_phone
        varchar found_location
        varchar message
        enum status "PENDING | IN_PROGRESS | ACCEPTED | REJECTED | RECOVERED"
        varchar submission_fingerprint
        varchar owner_notes
        datetime reviewed_at
        datetime accepted_at
        datetime rejected_at
        datetime recovered_at
    }

    notifications {
        bigint id PK
        bigint user_id FK
        enum type
        varchar title
        varchar message
        bigint related_item_id
        bigint related_request_id
        bit is_read
        datetime read_at
    }

    activity_logs {
        bigint id PK
        varchar actor_email
        bigint actor_user_id
        varchar action
        varchar target
        varchar detail
        datetime created_at
    }
```

## SQL Scripts & Migrations

| Script | Purpose | Idempotent |
|---|---|---|
| `backend/sql/init_novaid_db.sql` | Creates `novaid_db` schema (`utf8mb4_unicode_ci`) | Yes |
| `backend/sql/01_schema_novaid_db.sql` | Baseline MySQL 8 DDL for all 5 tables, FKs, and indexes | Yes |
| `backend/sql/02_user_preferences.sql` | Adds user notification & privacy columns safely | Yes |
| `backend/sql/verify_schema.sql` | Read-only column, FK, and index inspection query | Read-only |

## Indexing Strategy

- **User Lookups & Auth:** `idx_users_email` (unique) supports case-insensitive login and duplicate prevention.
- **QR & Item Filtering:** `idx_items_unique_code` and `idx_items_public_token` enforce global uniqueness and O(1) lookup on public QR scans; `(owner_id, status)` and `(owner_id, category)` accelerate owner dashboards.
- **Anti-Spam & Recovery Aggregations:** `(item_id, submission_fingerprint, created_at)` and `(item_id, finder_email, status)` back duplicate cooldown checks and pending limits without full table scans.
- **Audit & Notification Feeds:** `(user_id, is_read)` and `(user_id, created_at)` keep unread counts and inbox feeds fast even as log volume grows.

## Hibernate Configuration Notes

- `spring.jpa.open-in-view=false` is enforced so database connections are released immediately when `@Transactional` boundaries complete.
- Run baseline + migration scripts before starting production with `JPA_DDL_AUTO=validate`.
