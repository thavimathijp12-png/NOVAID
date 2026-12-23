# NOVAID Security Architecture

## Authentication & Token Management
- **Stateless JWT (HS256):** Signed using `JWT_SECRET` (validated at application startup to be at least 32 bytes / 256 bits).
- **Password Storage:** BCrypt with strength 12 (`BCryptPasswordEncoder(12)`); passwords are never trimmed, logged, or returned in DTOs.
- **Role Enforcement:** Public registration always assigns `ROLE_USER`. Admin routes (`/api/admin/**`) enforce `hasRole('ADMIN')` via both filter-chain URL rules and `@PreAuthorize`.

## Owner Isolation (IDOR Protection)
- Authenticated caller identity (`UserPrincipal`) comes strictly from the verified JWT subject—never from request parameters or request bodies.
- Item, image, QR, notification, and recovery endpoints verify `resource.getOwner().getId().equals(caller.getId())` inside transactional service boundaries.

## Abuse & Rate-Limit Controls
- **Authentication Rate Limiting:** `AuthRateLimiter` tracks sliding-window failed logins and registrations by resolved IP (`trust-forwarded-headers` defaults to `false` to block header spoofing).
- **Public Finder Anti-Spam:** `RecoveryRequestServiceImpl` enforces per-item submission rate windows, per-finder pending caps, and SHA-256 submission-fingerprint duplicate cooldowns.

## Privacy & File Safety
- **Public QR Projection:** `PublicQrItemResponse` omits owner email, phone, city, password hash, and internal user/item database IDs.
- **Image Upload Safety:** `ImageUploadValidator` verifies file extension, content type, size (<= 2 MB), and binary file-header signatures (`PNG`, `JPEG`, `WebP`) before saving outside web root, with transactional rollback cleanup and post-commit deletion of replaced assets.
- **HTTP Hardening:** `SecurityConfig` configures `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, and strict CORS origins.
