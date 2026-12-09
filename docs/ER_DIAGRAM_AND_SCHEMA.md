# SMART CAMPUS OS — ER Diagram & Normalized MySQL 8.0 Schema

Implemented in [V1__init_schema.sql](file:///d:/smart_hostel/backend/src/main/resources/db/migration/V1__init_schema.sql) and seeded with canonical RBAC & rules in [V2__seed_rbac_and_rules.sql](file:///d:/smart_hostel/backend/src/main/resources/db/migration/V2__seed_rbac_and_rules.sql).

## Entity Relationship Diagram

```mermaid
erDiagram
    users ||--o{ user_roles : assigned
    roles ||--o{ user_roles : maps
    roles ||--o{ role_permissions : grants
    permissions ||--o{ role_permissions : mapped
    users ||--o| residents : profile

    hostels ||--o{ buildings : contains
    buildings ||--o{ floors : contains
    floors ||--o{ rooms : contains
    rooms ||--o{ beds : contains
    residents ||--o{ room_allocations : holds
    beds ||--o{ room_allocations : allocated_to

    residents ||--o{ attendances : logs
    residents ||--o{ leave_requests : submits
    residents ||--o{ outpasses : requests

    menus ||--o{ meals : contains
    meals ||--o{ meal_selections : chosen_in
    residents ||--o{ meal_selections : selects
    meals ||--|| meal_counts : aggregates
    meals ||--o{ wastage_records : measures

    residents ||--o{ medical_visits : visits
    medical_visits ||--o{ prescriptions : prescribes
    medicines ||--o{ prescriptions : dispenses
    medicines ||--o{ stock_movements : tracks

    facilities ||--o{ equipment : owns
    facilities ||--o{ activities : hosts
    teams ||--o{ participations : enters
    activities ||--o{ participations : records
    residents ||--o{ participations : participates

    gym_access_rules ||--o{ gym_access_logs : evaluates
    residents ||--o{ gym_access_logs : checks
    workout_programs ||--o{ workout_sessions : guides
    residents ||--o{ workout_sessions : performs
    workout_sessions ||--o{ workout_exercises : includes
    exercises ||--o{ workout_exercises : uses

    events ||--o{ event_registrations : registers
    residents ||--o{ event_registrations : submits
    events ||--o{ event_attendances : tracks

    residents ||--o{ complaints : raises
    complaints ||--o{ complaint_status_history : logs
    complaints ||--o| work_orders : spawns
    rooms ||--o{ work_orders : targets
    assets ||--o{ work_orders : targets
    work_orders ||--o{ maintenance_records : produces

    assets ||--o{ asset_movements : moves
    assets ||--o{ asset_maintenances : repairs

    utility_meters ||--o{ utility_readings : captures
    utility_meters ||--o{ utility_expenses : bills

    fee_types ||--o{ fee_records : defines
    residents ||--o{ fee_records : billed
    fee_records ||--o{ payments : settles
    payments ||--|| receipts : issues

    notices ||--o{ notifications : triggers
    notifications ||--o{ notification_recipients : delivers
    users ||--o{ notification_recipients : receives
    users ||--o{ audit_logs : performs
```

## Summary of 14 Entity Groups
1. **Identity & Settings:** `users`, `roles`, `permissions`, `user_roles`, `role_permissions`, `system_settings`
2. **Accommodation:** `hostels`, `buildings`, `floors`, `rooms`, `beds`, `room_allocations`
3. **Resident & Ops:** `residents`, `attendances`, `leave_requests`, `outpasses`
4. **MessMate:** `menus`, `meals`, `meal_preferences`, `meal_selections`, `meal_counts`, `wastage_records`
5. **Dispensary:** `medicines`, `medical_visits`, `prescriptions`, `stock_movements`
6. **Sports:** `facilities`, `equipment`, `teams`, `activities`, `participations`
7. **Gym & Fitness:** `gym_access_rules`, `gym_access_logs`, `exercises`, `workout_programs`, `workout_sessions`, `workout_exercises`, `fitness_goals`
8. **Events:** `events`, `event_registrations`, `event_attendances`
9. **Operations:** `complaints`, `complaint_status_history`, `work_orders`, `maintenance_records`
10. **Assets:** `assets`, `asset_movements`, `asset_maintenances`
11. **Utilities:** `utility_meters`, `utility_readings`, `utility_expenses`
12. **Finance:** `fee_types`, `fee_records`, `payments`, `receipts`
13. **Communication:** `notices`, `notifications`, `notification_recipients`
14. **Audit:** `audit_logs`
