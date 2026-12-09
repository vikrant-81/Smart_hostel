# SMART CAMPUS OS — Smart Hostel Management System

An integrated, enterprise-grade hostel management platform built from the **Smart Hostel Management System Final Report** (HCST Farah, Mathura • CSE Project Group 06 • Academic Session 2026–2027).

## Technology Stack

- **Frontend:** React 18, Vite, Tailwind CSS, Lucide React, Recharts, Axios, React Router
- **Backend:** Java 21, Spring Boot 3.4.3, Spring Security (JWT + Configurable DB RBAC), Spring Data JPA, Flyway, SpringDoc OpenAPI
- **Database:** MySQL 8.0 (normalized schema across 14 entity groups, 48+ tables, foreign keys, unique constraints & indexes)

## Architecture Overview

```
d:\smart_hostel\
├── backend\                        # Spring Boot 3.4 REST API & Services
│   └── src\main\resources\db\migration\
│       ├── V1__init_schema.sql     # Complete MySQL 8.0 DDL (14 entity groups)
│       └── V2__seed_rbac_and_rules.sql # 11 roles, 45 permissions, rules, exercises & programs
├── frontend\                       # SMART CAMPUS OS React + Tailwind UI
└── docs\                           # ER Diagram, API Spec, Traceability Matrix
```

## Setup & Running Locally

### 1. MySQL Configuration
MySQL 8.0 must be running on `localhost:3306`. Flyway automatically creates/migrates `smart_campus_os`.
Configure credentials either via environment variables:
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```
Or copy `backend/src/main/resources/application-local.yml.example` to `backend/src/main/resources/application-local.yml`.

### 2. Run Backend
```powershell
cd d:\smart_hostel\backend
mvn spring-boot:run
```
Swagger / OpenAPI docs: `http://localhost:8080/swagger-ui.html`

### 3. Run Frontend
```powershell
cd d:\smart_hostel\frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

## Demo Accounts (when `app.seed-demo-data=true`)
Password for all seeded development accounts: `Campus@2026`
- `superadmin` (`SUPER_ADMIN`)
- `hosteladmin` (`HOSTEL_ADMIN`)
- `warden` (`WARDEN`)
- `resident1` (`RESIDENT`, Year 4) / `resident2` (`RESIDENT`, Year 1)
- `mess` (`MESS_MANAGER`)
- `medical` (`MEDICAL_STAFF`)
- `security` (`SECURITY_STAFF`)
- `maintenance` (`MAINTENANCE_STAFF`)
- `sports` (`SPORTS_GYM_STAFF`)
- `inventory` (`INVENTORY_MANAGER`)
- `finance` (`FINANCE_STAFF`)

## Key Business Rules Enforced
1. **Transactional Bed Allotment (`AllocateBed`):** Pessimistic locking on `beds`, eligibility & active-conflict checks, atomic occupancy update, audit event & notification.
2. **Free Hostel Gym Policy:** Zero fees, subscriptions, or bookings. Morning `06:00–08:00` (Years 1–4), Evening `17:00–20:00` (Years 2–4 only), configurable end-exclusive rules via `/api/gym/rules`.
3. **MessMate Separation:** Reproducible `MealCount.selectedCount` from deadline-enforced `MealSelection`s, distinct from `preparedQuantity`, `servedQuantity`, and `WastageRecord`.
4. **Medical & Finance Isolation:** Medical clinical notes protected from non-medical staff and redacted in resident summaries; Finance payments require authorized verification before issuing receipts.
5. **Security Separation of Duties:** Security Staff can verify exit/return of `APPROVED` outpasses, never approve/reject requests.
