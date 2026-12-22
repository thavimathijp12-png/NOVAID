# NOVAID Backend (Spring Boot 3.4.3 / Java 17)

## Required Environment Variables

Before starting the backend against MySQL 8 (`novaid_db`), configure these environment variables (see [`.env.example`](.env.example)):

- `DB_HOST` (default `localhost`), `DB_PORT` (default `3306`), `DB_NAME` (default `novaid_db`)
- `DB_USERNAME` and `DB_PASSWORD` (MySQL 8 credentials)
- `JWT_SECRET` (**required at startup**, minimum 32 UTF-8 bytes / 256 bits)
- `CORS_ALLOWED_ORIGINS` (default `http://localhost:5173`)

## Database Schema Provisioning & Verification (MySQL 8)

1. Create the `novaid_db` database (UTF-8mb4):
   ```powershell
   mysql -u <mysql_user> -p < backend/sql/init_novaid_db.sql
   ```
2. Apply the idempotent baseline schema DDL (`CREATE TABLE IF NOT EXISTS` for `users`, `digital_items`, `recovery_requests`, `notifications`, and `activity_logs`):
   ```powershell
   mysql -u <mysql_user> -p novaid_db < backend/sql/01_schema_novaid_db.sql
   ```
3. Run the read-only verification queries (tables, columns, foreign keys, unique constraints, and indexes):
   ```powershell
   mysql -u <mysql_user> -p novaid_db < backend/sql/verify_schema.sql
   ```
4. With the baseline DDL applied, Hibernate `JPA_DDL_AUTO=validate` can be used in strict production environments to verify JPA entity alignment without mutating schema structure.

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
