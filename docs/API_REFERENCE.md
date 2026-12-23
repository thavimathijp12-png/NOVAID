# NOVAID REST API Reference

Base URL: `http://localhost:8080/api`

All authenticated routes require `Authorization: Bearer <jwt>`. Error payloads follow `ApiErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`, and optional `validationErrors`).

## 1. Authentication & Health
- `GET /api/health` — Public health status and database connectivity check (`UP` / `DEGRADED`).
- `POST /api/auth/register` — Registers a standard `ROLE_USER` account; IP rate-limited (`429`).
- `POST /api/auth/login` — Authenticates email/password and returns Bearer JWT; failed attempts IP rate-limited (`429`).

## 2. User Profile & Preferences (`ROLE_USER` / `ROLE_ADMIN`)
- `GET /api/users/me` — Returns authenticated user's profile and saved preferences.
- `PUT /api/users/me` — Updates `fullName`, `phone`, `city`, `emailNotifications`, `recoveryAlerts`, and `privacyMaskContact`.
- `PUT /api/users/me/password` — Validates current password and enforces strong new password policy.

## 3. Digital Item Vault & QR Identity (`Owner-Only`)
- `POST /api/items` — Creates a registered digital item with unique code (`NVD-XX-NNNNNN`) and cryptographically random QR token (`nvq_...`).
- `GET /api/items` — Lists caller's items (`search`, `category`, `status`, `page`, `size`, `sortBy`, `sortDir`).
- `GET /api/items/{id}` / `PUT /api/items/{id}` / `DELETE /api/items/{id}` — Item details, updates, and deletion.
- `POST /api/items/{id}/image` / `GET /api/items/{id}/image` — Validated image upload (PNG/JPEG/WebP up to 2 MB) and protected binary retrieval.
- `PATCH /api/items/{id}/lost-mode` — Activates/deactivates Lost Mode (`lostModeActive`, `lostMessage`).
- `GET /api/items/{id}/qr` — Returns `QrDetailsResponse` with recovery URL and token metadata.
- `GET /api/items/{id}/qr/image` — Generates ZXing PNG QR image (`size`, `download`).
- `POST /api/items/{id}/qr/regenerate` — Rotates `publicToken`, immediately invalidating previous QR links.

## 4. Public QR Recovery Portal (No Auth Required)
- `GET /api/public/qr/{publicToken}` — Returns privacy-safe `PublicQrItemResponse` (never exposes owner email, phone, password, or internal IDs).
- `POST /api/public/recovery-requests` — Submits finder report (`publicToken`, `finderName`, `finderEmail`, `finderPhone`, `foundLocation`, `message`) protected by duplicate cooldown and window rate limits.

## 5. Recovery Workflows, Notifications & Dashboard (`Owner-Only`)
- `GET /api/recovery-requests` / `GET /api/recovery-requests/{id}` — Owner recovery request inbox and detail view.
- `PATCH /api/recovery-requests/{id}/status` — Status workflow update (`PENDING` -> `IN_PROGRESS` / `ACCEPTED` / `REJECTED` / `RECOVERED`).
- `POST /api/recovery-requests/{id}/accept`, `/reject`, `/recover` — Convenience workflow action endpoints with optional `ownerNotes`.
- `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`.
- `GET /api/dashboard/summary` — Consolidated owner item/recovery KPIs and recent alerts.

## 6. Administrator Console (`ROLE_ADMIN` Only)
- `GET /api/admin/overview` — Platform aggregate counts across users, items, recoveries, and recent audit logs.
- `GET /api/admin/users`, `PATCH /api/admin/users/{userId}/toggle-status`.
- `GET /api/admin/items`, `GET /api/admin/recovery-requests`, `GET /api/admin/activity-logs`.
