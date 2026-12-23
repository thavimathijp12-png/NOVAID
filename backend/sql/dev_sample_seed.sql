-- NOVAID Optional QA/Demo Seed Data Script (MySQL 8, Idempotent)
-- Intended ONLY for local QA or staging test databases — do NOT run on production databases containing live users.
-- Uses INSERT IGNORE on unique natural keys so repeated executions remain safe.

INSERT IGNORE INTO users (
    full_name, email, password, phone, city, role, active,
    email_notifications, recovery_alerts, privacy_mask_contact,
    created_at, updated_at
) VALUES (
    'NOVAID Demo Owner',
    'demo.owner@novaid.local',
    '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW',
    '+1 415 555 0100',
    'San Francisco, CA',
    'USER',
    b'1', b'1', b'1', b'1',
    UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
);

INSERT IGNORE INTO digital_items (
    owner_id, unique_item_code, public_token, name, category, brand, model,
    description, status, lost_mode_active, lost_at, lost_message,
    show_public_description, created_at, updated_at
)
SELECT
    u.id,
    'NVD-LP-900001',
    'nvq_seed_demo_token_01',
    'Seeded Studio Laptop',
    'LAPTOPS',
    'Apple',
    'MacBook Pro 14',
    'Demo QA workstation seeded for isolated database verification.',
    'LOST',
    b'1',
    UTC_TIMESTAMP(6),
    'Please hand in to campus concierge desk.',
    b'1',
    UTC_TIMESTAMP(6),
    UTC_TIMESTAMP(6)
FROM users u
WHERE u.email = 'demo.owner@novaid.local';
