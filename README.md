# NOVAID – Smart Digital Identity & Recovery Platform

> **Your Identity. Your Security. Your Control.**

NOVAID is a full-stack, privacy-preserving digital asset identity and lost-item recovery platform built with **React 18**, **Spring Boot 3.4.3 (Java 17)**, **Spring Security (JWT + BCrypt)**, **ZXing QR Code Generation**, and **MySQL 8**.

Owners register high-value devices, wallets, and official documents to generate cryptographically random, revocable QR identities. If a belonging is lost, any finder scanning the QR tag sees only privacy-safe item details and optional Lost Mode instructions—never the owner's email, phone number, or home address—and can submit a structured recovery request directly inside NOVAID.

---

## Key Features

### Standard User & Privacy Controls
- **JWT Authentication & Account Management:** Registration, login, profile updates (`fullName`, `phone`, `city`), and password rotation backed by BCrypt (strength 12) and stateless HS256 JWT validation.
- **Digital Belonging Vault (`DigitalItem`):** Full CRUD across categories (`Mobile Phones`, `Laptops`, `Wallets`, `Bags`, `Watches`, `Documents`, `Certificates`, `Other Personal Belongings`) with server-side search, category/status filtering, sorting, and `PagedResponse` pagination.
- **Secure Image Uploads:** Authenticated multipart PNG/JPG/WEBP uploads (2 MB limit) with extension, MIME, magic-byte validation, and protected binary retrieval via `GET /api/items/{id}/image`.
- **ZXing QR Identity Engine & Rotation:** Real server-generated QR PNG codes (`data:image/png;base64,...` and downloadable `.png`), non-guessable `nvq_` tokens, and one-click token rotation that immediately invalidates compromised or lost stickers (`404` on old tokens).
- **Lost Mode & Privacy-Safe Public Portal:** One-click Lost Mode toggle with custom public recovery instructions, optional lost timestamps, and owner description masking (`showPublicDescription`).
- **Recovery Request Workflow & Anti-Spam:** Unauthenticated finder submissions with input validation, duplicate cooldowns, per-finder pending limits, per-item rate windows, and owner transitions (`PENDING` → `ACCEPTED` / `IN_PROGRESS` / `REJECTED` → `RECOVERED`).
- **In-App Notifications & Dashboard Analytics:** Automatic alerts on recovery submissions, Lost Mode toggles, and recovery state transitions, with unread counts, mark-read/read-all, and owner summary metrics.

### Administrator Governance (`ROLE_ADMIN`)
- **Platform Overview (`/admin`):** Real-time aggregate counts across users, items, Lost Mode inventory, recovery states, and recent audit activity.
- **User, Item & Recovery Management:** Paginated administrative tables with search/filter controls, safe user account suspension/activation (`ACTIVE` ↔ `SUSPENDED`), and recovery request inspection.
- **Security Audit Trail (`/admin/activity`):** Chronological `ActivityLog` records covering authentication, registrations, Lost Mode toggles, QR token rotations, recovery actions, and admin governance events.

---

## Architecture & Security Design

```text
+---------------------------+        HTTPS / JSON + Bearer JWT        +-----------------------------------+
|   React 18 + Vite 7 SPA   |  <----------------------------------->  |    Spring Boot 3.4.3 REST API     |
|  Tailwind CSS v4 + Axios  |                                         |     Java 17 · Spring Security     |
+---------------------------+                                         +-----------------------------------+
  - AuthContext & RoleRoute                                             - Stateless JWT Filter (JJWT 0.12.6)
  - Strict API mode default                                             - RBAC (@PreAuthorize ROLE_ADMIN)
  - Blob JWT image & QR fetch                                           - Owner-derived service isolation
  - Interactive /qr-demo preview                                        - GlobalExceptionHandler + validation
                                                                        - ZXing 3.5.3 QR + HikariCP Pool
                                                                                        |
                                                                                        v
                                                                      +-----------------------------------+
                                                                      |             MySQL 8               |
                                                                      |            (novaid_db)            |
                                                                      +-----------------------------------+
                                                                        users · digital_items · notifications
                                                                        recovery_requests · activity_logs
```

### Security & Privacy Controls Verified
- **No Trust in Client Owner IDs:** All item, notification, dashboard, and recovery mutations resolve ownership directly from `@AuthenticationPrincipal UserPrincipal`, returning `403 Forbidden` on cross-user IDOR attempts.
- **Startup Secret Validation:** `JwtService` enforces `JWT_SECRET` presence and minimum 256-bit (32-byte) key length on startup; suspended accounts are immediately rejected even with previously issued tokens (`401 Unauthorized`).
- **Role-Locked Public Registration:** `POST /api/auth/register` always creates `ROLE_USER` accounts regardless of request body fields; initial `ADMIN` provisioning uses environment-gated `AdminBootstrapInitializer`.
- **PII-Free Public Projections:** `PublicQrItemResponse` projects only sanitized item fields and `"Verified NOVAID Owner"`, stripping owner email, phone, password hashes, and internal user IDs.
- **Zero Committed Secrets:** `.env` files, upload directories, and build outputs are excluded via `.gitignore`; all credentials come from runtime environment variables.

---

## Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Frontend** | React 18, Vite 7, Tailwind CSS v4 (`@tailwindcss/vite`), React Router v7, Axios 1.7, Lucide React |
| **Backend** | Java 17, Spring Boot 3.4.3, Spring Web, Spring Data JPA (Hibernate), Spring Security, Bean Validation |
| **QR & Auth** | JJWT `0.12.6` (HS256), BCrypt (`strength=12`), Google ZXing (`core` + `javase` `3.5.3`) |
| **Database** | MySQL 8 (`mysql-connector-j`, HikariCP), H2 (isolated automated test profile in MySQL mode) |
| **Testing** | JUnit 5, Spring MockMvc, Node.js `node:test` API Integration Suite, Chrome DevTools Protocol QA |

---

## Project Structure

```text
NOVAID/
├── .gitignore
├── README.md
├── docs/
│   └── screenshots/                  # Verified Phase 10 browser QA screenshots
├── backend/
│   ├── .env.example                  # Backend MySQL 8 & JWT template (no secrets)
│   ├── README.md                     # Backend env & initial ADMIN bootstrap guide
│   ├── pom.xml
│   ├── sql/
│   │   ├── init_novaid_db.sql        # MySQL 8 schema creation script (novaid_db)
│   │   ├── 01_schema_novaid_db.sql   # Idempotent baseline DDL matching JPA entities
│   │   ├── 02_user_preferences.sql   # Idempotent additive user preference migration
│   │   └── verify_schema.sql         # Read-only INFORMATION_SCHEMA verification queries
│   └── src/
│       ├── main/
│       │   ├── java/com/novaid/
│       │   │   ├── config/           # SecurityConfig, CorsConfig, AppProperties, AdminBootstrapInitializer
│       │   │   ├── controller/       # 10 REST controllers (/api/auth, /items, /public, /admin, ...)
│       │   │   ├── dto/              # Request/Response records, PagedResponse, ApiErrorResponse
│       │   │   ├── entity/           # User, DigitalItem, RecoveryRequest, Notification, ActivityLog
│       │   │   ├── exception/        # GlobalExceptionHandler & domain exceptions
│       │   │   ├── repository/       # Spring Data JPA repositories & Specifications
│       │   │   ├── security/         # JwtService, JwtAuthenticationFilter, UserPrincipal, EntryPoints
│       │   │   ├── service/          # Interfaces & service implementations
│       │   │   └── util/             # TokenGenerator, ImageUploadValidator
│       │   └── resources/
│       │       └── application.properties
│       └── test/
│           ├── java/com/novaid/      # Unit & MockMvc integration tests (75 tests)
│           └── resources/
│               └── application-test.properties
└── frontend/
    ├── .env.example                  # Frontend VITE_API_BASE_URL & VITE_DATA_MODE=api template
    ├── package.json
    ├── vite.config.js
    ├── public/                       # Brand SVG/PNG favicons & web manifest
    ├── tests/
    │   └── apiIntegration.test.mjs   # Frontend service contract & live E2E integration suite
    └── src/
        ├── api/                      # axiosClient (JWT bearer injection, multipart & 401 handling)
        ├── components/               # UI primitives, Layouts, Sidebar, Navbar, AuthenticatedImage, Pagination
        ├── config/                   # env.js (strict API mode default)
        ├── constants/                # Categories, statuses, roles, upload constraints
        ├── context/                  # AuthContext & ToastContext
        ├── mock/                     # Lazy-loaded dev mock store (when VITE_DATA_MODE=mock)
        ├── pages/                    # public/ (8 routes), app/ (11 routes), admin/ (5 routes)
        ├── services/                 # Domain API services (auth, user, dashboard, item, recovery, notification, admin)
        └── utils/                    # Validators & date/URL formatters
```

---

## Screenshots

| Landing Page | Interactive Public QR Demo (`/qr-demo`) |
| :---: | :---: |
| ![NOVAID Landing Page](docs/screenshots/landing.png) | ![Interactive Public QR Demo](docs/screenshots/public-qr-demo.png) |

| Member Dashboard | Printable ZXing QR Card |
| :---: | :---: |
| ![Member Dashboard](docs/screenshots/user-dashboard.png) | ![ZXing QR Code Details](docs/screenshots/qr-details.png) |

| Lost Mode & Protected Item Details | Public QR Finder Portal (PII Masked) |
| :---: | :---: |
| ![Lost Mode Item Details](docs/screenshots/item-details-lost.png) | ![Public QR Finder](docs/screenshots/public-qr-finder.png) |

| Recovery Lifecycle Management | Admin Governance & Audit Trail |
| :---: | :---: |
| ![Recovery Details](docs/screenshots/recovery-workflow.png) | ![Admin Activity Logs](docs/screenshots/admin-activity.png) |

---

## Setup & Running Locally

### Prerequisites
- **Java 17+** (`java -version`)
- **Apache Maven 3.9+** (`mvn -v`)
- **Node.js 18+** (tested with Node `v24.18.0` / npm `11.16.0`)
- **MySQL 8.0+** running locally on port `3306`

### 1. Provision the MySQL 8 Database

Run the included SQL initialization script against your local MySQL 8 instance:

```sql
SOURCE backend/sql/init_novaid_db.sql;
```

Or via CLI:

```powershell
mysql -u <your_mysql_username> -p < backend/sql/init_novaid_db.sql
```

This creates `novaid_db` with `utf8mb4` / `utf8mb4_unicode_ci`. For explicit DDL provisioning or upgrades before booting with `JPA_DDL_AUTO=validate`, apply the idempotent SQL scripts in `backend/sql/`:

```powershell
mysql -u <your_mysql_username> -p novaid_db < backend/sql/01_schema_novaid_db.sql
mysql -u <your_mysql_username> -p novaid_db < backend/sql/02_user_preferences.sql
mysql -u <your_mysql_username> -p novaid_db < backend/sql/verify_schema.sql
```

### 2. Configure Backend Environment (`backend/.env`)

Create `backend/.env` from `backend/.env.example` (gitignored—never commit real secrets):

```powershell
Copy-Item backend/.env.example backend/.env
```

Set your local credentials and a strong random 256-bit (32+ byte) `JWT_SECRET`:

```properties
SERVER_PORT=8080
SPRING_PROFILES_ACTIVE=dev

DB_HOST=localhost
DB_PORT=3306
DB_NAME=novaid_db
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
DB_USE_SSL=false
JPA_DDL_AUTO=update

CORS_ALLOWED_ORIGINS=http://localhost:5173
JWT_SECRET=replace_with_a_secure_random_256_bit_secret_key
JWT_EXPIRATION_MS=86400000

ADMIN_BOOTSTRAP_ENABLED=false
```

*(Optional)* To seed the first `ADMIN` account on a fresh database, temporarily set `ADMIN_BOOTSTRAP_ENABLED=true`, `ADMIN_BOOTSTRAP_EMAIL`, and `ADMIN_BOOTSTRAP_PASSWORD` for the first boot, then set `ADMIN_BOOTSTRAP_ENABLED=false` afterwards.

### 3. Configure Frontend Environment (`frontend/.env`)

```powershell
Copy-Item frontend/.env.example frontend/.env
```

Default `frontend/.env` connects directly to the Spring Boot backend:

```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_DATA_MODE=api
VITE_APP_NAME=NOVAID
```

*(Set `VITE_DATA_MODE=mock` only when you intentionally want offline browser demo mode without a running backend.)*

### 4. Start Backend & Frontend

**Terminal 1 – Backend (`http://localhost:8080`):**
```powershell
cd backend
mvn spring-boot:run
```

**Terminal 2 – Frontend (`http://localhost:5173`):**
```powershell
cd frontend
npm install
npm run dev
```

Verify database health at `http://localhost:8080/api/health` (`status: "UP"`, `database: "UP"`), then open `http://localhost:5173/`.

---

## REST API Documentation

All protected routes require `Authorization: Bearer <jwt>`. List endpoints return `PagedResponse<T>` (`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`), and failures return `ApiErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`, optional `validationErrors`).

### Public & Authentication Endpoints
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Application & live MySQL connectivity status (`database: UP/DOWN`) |
| `POST` | `/api/auth/register` | Public | Register a `ROLE_USER` account; returns JWT & safe user profile |
| `POST` | `/api/auth/login` | Public | Authenticate credentials; returns JWT & user profile |
| `GET` | `/api/public/qr/{publicToken}` | Public | Privacy-safe item lookup (returns `404` if revoked/unknown; masks owner PII) |
| `POST` | `/api/public/recovery-requests` | Public | Submit finder recovery report with anti-spam & rate-limit enforcement |

### User Profile, Dashboard & Notifications (`ROLE_USER` / `ROLE_ADMIN`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/users/me` | Fetch current authenticated user profile |
| `PUT` | `/api/users/me` | Update `fullName`, `phone`, `city`, and persistent `emailNotifications` / `recoveryAlerts` / `privacyMaskContact` settings |
| `PUT` | `/api/users/me/password` | Change password after verifying current password |
| `GET` | `/api/dashboard/summary` | Aggregated item counts, recovery breakdown, recent items, recent activity |
| `GET` | `/api/notifications` | Paginated notifications (`unreadOnly`, `page`, `size`, `sortDir`) |
| `GET` | `/api/notifications/unread-count` | Unread notification counter |
| `PATCH` | `/api/notifications/{id}/read` | Mark single notification read (owner-checked) |
| `PATCH` | `/api/notifications/read-all` | Mark all notifications for caller as read |

### Digital Items, QR Identity, Lost Mode & Recovery (Owner-Isolated)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/items` | Paginated owner items (`search`, `category`, `status`, `page`, `size`, `sortBy`, `sortDir`) |
| `POST` | `/api/items` | Register new item and generate unique item code + `nvq_` QR token |
| `GET` | `/api/items/{id}` | Get owned item details |
| `PUT` | `/api/items/{id}` | Update owned item metadata & privacy flags |
| `DELETE` | `/api/items/{id}` | Delete owned item, stored image, and associated recovery history |
| `POST` | `/api/items/{id}/image` | Multipart PNG/JPG/WEBP image upload (`file` part, max 2 MB) |
| `GET` | `/api/items/{id}/image` | Fetch uploaded item image bytes with owner authorization |
| `PATCH` | `/api/items/{id}/lost-mode` | Activate/deactivate Lost Mode (`lostModeActive`, `lostAt`, `lostMessage`) |
| `GET` | `/api/items/{id}/qr` | Get QR metadata, public recovery URL, and ZXing PNG data URI |
| `GET` | `/api/items/{id}/qr/image` | Download ZXing QR PNG bytes (`size`, `download`) |
| `POST` | `/api/items/{id}/qr/regenerate` | Rotate public QR token and invalidate previous token immediately |
| `GET` | `/api/recovery-requests` | Paginated finder requests for caller's items (`status`, `itemId`) |
| `GET` | `/api/recovery-requests/{id}` | View owned recovery request details |
| `PATCH` | `/api/recovery-requests/{id}/status` | Transition recovery status (`ACCEPTED`, `IN_PROGRESS`, `REJECTED`, `RECOVERED`) |
| `POST` | `/api/recovery-requests/{id}/accept` | Convenience action to accept a pending recovery request |
| `POST` | `/api/recovery-requests/{id}/reject` | Convenience action to reject a recovery request |
| `POST` | `/api/recovery-requests/{id}/recover` | Mark item recovered and clear Lost Mode |

### Admin Management Endpoints (`@PreAuthorize("hasRole('ADMIN')")`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/admin/status` | Verify `ROLE_ADMIN` console authorization |
| `GET` | `/api/admin/overview` | Platform-wide user, item, recovery metrics & recent audit logs |
| `GET` | `/api/admin/users` | Paginated users (`search`, `role`, `active`, `page`, `size`, `sortBy`, `sortDir`) |
| `PATCH` | `/api/admin/users/{userId}/toggle-status` | Suspend/reactivate non-admin accounts (`ACTIVE` ↔ `SUSPENDED`) |
| `GET` | `/api/admin/items` | Paginated platform items (`search`, `category`, `status`) |
| `GET` | `/api/admin/recovery-requests` | Paginated platform recovery requests (`status`, `search`) |
| `GET` | `/api/admin/activity-logs` | Paginated security & domain audit logs (`action`, `search`) |

---

## Testing & Verification Commands

### Backend Automated Suite (JUnit 5 + MockMvc + H2 MySQL Mode)
```powershell
cd backend
mvn test -B
```
Verified **99+ automated tests passing** across authentication, IP rate limiting, security headers, JWT startup validation, CRUD/IDOR protection, atomic image upload cleanup, ZXing QR generation/rotation, Lost Mode, recovery anti-spam/lifecycle, notifications, optimized `GROUP BY` dashboard/admin analytics, JPA specification persistence, and comprehensive API integration tests.

### Frontend API Integration Suite & Production Build
```powershell
cd frontend
npm test
npm run build
```

### Live End-to-End Test Against Running Backend + MySQL 8
With Spring Boot running on `http://localhost:8080`:
```powershell
cd frontend
$env:NOVAID_LIVE_E2E = "true"
npm test
```

---

## Team & Contributors

| Contributor | GitHub Profile | Module Ownership & Responsibilities |
| :--- | :--- | :--- |
| **Thavimathi** | [@thavimathijp12-png](https://github.com/thavimathijp12-png) | Frontend Architecture, React UI/UX, API Integration, End-to-End QA & Repository Maintainer |
| **Varshini** | [@varshinisathasivam](https://github.com/varshinisathasivam) | Backend Security, Rate Limiting, Validation, Admin CSV Export, API/Security Docs & UI Accessibility/Testing |
| **Kirubhashree S** | [@kirubhashree06](https://github.com/kirubhashree06) | MySQL 8 Schema & Migrations, Query Optimization, Persistence/Integration Testing & Deployment Docs |

