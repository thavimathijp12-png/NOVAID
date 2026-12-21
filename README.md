# NOVAID – Smart Digital Identity & Recovery Platform

> **Your Identity. Your Security. Your Control.**

NOVAID is a privacy-preserving digital identity and lost-item recovery platform. Owners register valuable belongings and documents to receive unique, non-guessable QR identities. When an item is lost, a finder can scan the QR code to open a privacy-safe public recovery portal and submit a recovery request—without ever seeing the owner's personal phone number, email address, or home address.

---

## Current Project Scope

- **Completed:** Phase 1 & Phase 2 (Frontend Foundation, Complete 22-Page UI, QA Fixes, and Browser Branding)
- **Active Data Architecture:** Frontend **Development Mock Mode** (`VITE_DATA_MODE=mock`) backed by an isolated `localStorage` stateful store (`src/mock/mockStore.js`) and realistic sample data (`src/mock/seedData.js`).
- **Planned Future Phases:** Backend integration with **Java 17, Spring Boot 3.x, Spring Security (JWT + BCrypt), MySQL 8, and ZXing QR generation** (Phases 3–12). No backend services or paid APIs are required to run the frontend today.

---

## Tech Stack (Frontend)

- **Framework:** React 18 (JavaScript) + Vite 7
- **Styling:** Tailwind CSS v4 (`@tailwindcss/vite`)
- **Routing:** React Router DOM v7
- **Icons:** Lucide React
- **HTTP Client:** Axios (pre-configured with JWT request/response interceptors for future API integration)

---

## Project Structure

```text
NOVAID/
├── .gitignore
├── README.md
└── frontend/
    ├── .env.example
    ├── index.html
    ├── package.json
    ├── vite.config.js
    ├── public/
    │   ├── apple-touch-icon.png
    │   ├── favicon-16x16.png
    │   ├── favicon-32x32.png
    │   ├── favicon.svg
    │   └── site.webmanifest
    └── src/
        ├── api/            # Centralized Axios client & token helpers
        ├── components/     # NOVAID logo, reusable UI primitives, layouts, route guards
        ├── config/         # Environment and mock/api mode flags
        ├── constants/      # Categories, item/recovery statuses, roles, upload limits
        ├── context/        # AuthContext & ToastContext
        ├── mock/           # Separated dev mock store & seeded sample data
        ├── pages/
        │   ├── public/     # Landing, About, Features, Login, Register, Public QR Finder, 404
        │   ├── app/        # Dashboard, Items CRUD, QR Details, Lost Items, Recoveries, Notifications, Profile, Settings
        │   └── admin/      # Role-protected Admin Dashboard, Users, Items, Recoveries, Activity Logs
        ├── services/       # Domain service layer switching cleanly between mock and REST API
        └── utils/          # Date/URL formatters and form/image validators
```

---

## Setup & Installation

### Prerequisites
- Node.js `>= 18` (verified with Node `v24.18.0` and npm `11.16.0`)

### 1. Clone and Install Dependencies

```bash
git clone https://github.com/thavimathijp12-png/NOVAID.git
cd NOVAID/frontend
npm install
```

### 2. Configure Environment Variables

Copy `.env.example` to `.env` inside `frontend/`:

```bash
cp .env.example .env
```

Default frontend environment settings:

```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_DATA_MODE=mock
VITE_APP_NAME=NOVAID
```

> Keep `VITE_DATA_MODE=mock` enabled while running the standalone frontend. Switching to `api` will route requests through `src/api/axiosClient.js` to the Spring Boot backend once implemented.

### 3. Run the Development Server

```bash
npm run dev
```

Open the local Vite URL printed in the terminal (default `http://localhost:5173`).

---

## Development Sample Accounts (Mock Mode)

When `VITE_DATA_MODE=mock` is active, a `DEV MOCK MODE` badge is shown in the header and you can sign in using either seeded account (or quick-fill buttons on `/login`):

- **Standard User (`ROLE_USER`):** `alex.mercer@novaid.io` / `User@1234`
- **Administrator (`ROLE_ADMIN`):** `admin@novaid.io` / `Admin@1234`

You can also test the unauthenticated **Public QR Finder** flow directly at:
- `/recover/nvq_8f4a9c2e71b04d3a92e1`

To restore the browser mock dataset to its original seeded state, open **Settings → Reset Sample Data**.

---

## Build & Frontend Testing Instructions

### Production Build Verification

```bash
cd frontend
npm run build
```

This outputs the production bundle into `frontend/dist/`.

### Manual & Functional Verification Checklist

1. **Public Pages:** Verify `/`, `/features`, `/about`, `/login`, `/register`, and `/recover/nvq_8f4a9c2e71b04d3a92e1`.
2. **Role Isolation:** Sign in as the standard user and verify `/admin` redirects to `/dashboard` with no admin menu visible. Sign in as the administrator to verify `/admin`, `/admin/users`, `/admin/items`, `/admin/recoveries`, and `/admin/activity`.
3. **Item & QR Workflows:** Register an item (`/items/new`), search/filter (`/items`), inspect & download/print QR (`/items/:id/qr`), toggle Lost Mode (`/items/:id` and `/lost-items`), submit a public recovery request, and review status updates + notifications (`/recovery-requests`, `/notifications`).
4. **Browser Preview:** Verify the NOVAID shield favicon and tab title (`NOVAID – Smart Digital Identity & Recovery Platform`).

---

## Future Backend Integration Plan

- **Phase 3–4:** Java 17 + Spring Boot 3.x layered API (`controller`, `service`, `repository`, `entity`, `dto`, `mapper`, `security`, `config`) + MySQL 8 normalized schema.
- **Phase 5–8:** JWT authentication, BCrypt password hashing, ownership enforcement, ZXing QR code image generation, Lost Mode, and recovery request workflows.
- **Phase 9–12:** Live frontend-backend integration (`VITE_DATA_MODE=api`), JUnit 5 + Mockito automated tests, and production deployment readiness.
