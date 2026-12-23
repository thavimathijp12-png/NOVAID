# NOVAID Deployment & Operations Checklist

## 1. MySQL 8 Provisioning
1. Run `backend/sql/init_novaid_db.sql` to create `novaid_db` (`utf8mb4` / `utf8mb4_unicode_ci`).
2. Run `backend/sql/01_schema_novaid_db.sql` for baseline tables, foreign keys, and core indexes.
3. Run incremental migrations idempotently (`backend/sql/02_user_preferences.sql` and any index migrations).
4. Verify schema layout using `backend/sql/verify_schema.sql` and read-only checks in `backend/sql/integrity_audit_novaid_db.sql`.

## 2. Backend Configuration (`backend/.env`)
- Set `DB_HOST`, `DB_PORT`, `DB_NAME=novaid_db`, `DB_USERNAME`, and `DB_PASSWORD`.
- Provide a cryptographic `JWT_SECRET` (minimum 32 bytes / 256 bits).
- Set `CORS_ALLOWED_ORIGINS` and `FRONTEND_BASE_URL` to your deployed frontend origin.
- Set `JPA_DDL_AUTO=validate` in staging and production after SQL scripts are applied.
- Enable `AUTH_TRUST_FORWARDED_HEADERS=true` ONLY behind a verified reverse proxy (Nginx, ALB, Cloudflare).

## 3. Build & Verification Commands
```bash
# Backend verification & package
cd backend && mvn clean test package -B

# Frontend lint, unit tests & production bundle
cd frontend && npm ci && npm run lint && npm test && npm run build
```
