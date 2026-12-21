# NOVAID Backend (Spring Boot 3.4.3 / Java 17)

## Required Environment Variables

Before starting the backend against MySQL 8 (`novaid_db`), configure these environment variables (see [`.env.example`](.env.example)):

- `DB_HOST` (default `localhost`), `DB_PORT` (default `3306`), `DB_NAME` (default `novaid_db`)
- `DB_USERNAME` and `DB_PASSWORD` (MySQL 8 credentials)
- `JWT_SECRET` (**required at startup**, minimum 32 UTF-8 bytes / 256 bits)
- `CORS_ALLOWED_ORIGINS` (default `http://localhost:5173`)

## Initial ADMIN Provisioning

Public registration (`POST /api/auth/register`) always assigns `ROLE_USER` and never allows `ADMIN` creation.

To provision the first `ADMIN` account on a fresh database without hardcoding credentials:

1. Ensure MySQL `novaid_db` exists (`backend/sql/init_novaid_db.sql`).
2. Set these environment variables for the initial boot:
   ```powershell
   $env:ADMIN_BOOTSTRAP_ENABLED = "true"
   $env:ADMIN_BOOTSTRAP_NAME = "NOVAID Administrator"
   $env:ADMIN_BOOTSTRAP_EMAIL = "admin@novaid.io"
   $env:ADMIN_BOOTSTRAP_PASSWORD = "<strong-unique-admin-password>"
   ```
3. Start the backend (`mvn spring-boot:run`). `AdminBootstrapInitializer` creates the initial `ADMIN` user only if no `ADMIN` account already exists, hashing the password with BCrypt.
4. Set `ADMIN_BOOTSTRAP_ENABLED=false` (or unset the bootstrap password) after provisioning. Existing `ADMIN` accounts are never overwritten.
