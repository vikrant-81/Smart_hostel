# SMART CAMPUS OS — REST API Specification

All endpoints return standard `ApiResponse<T>` (`{ success, message, data, errors, timestamp }`), enforce DTO boundaries (no JPA entities leaked on protected Auth/Resident/Hostel/Mess/Medical/Gym flows), and validate JWT + RBAC `@PreAuthorize` authorities on the backend. Interactive OpenAPI docs are available at `/swagger-ui.html`.

| Resource Group | Endpoints | Required Authorities |
|---|---|---|
| Auth | `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, `POST /api/auth/change-password` | Public (`login`/`logout`) / Authenticated |
| Users & RBAC | `GET/POST/PUT /api/users`, `GET /api/roles`, `GET /api/roles/permissions`, `PUT /api/roles/{id}/permissions` | `USER:MANAGE`, `ROLE:MANAGE` |
| Settings | `GET /api/settings`, `PUT /api/settings/{key}` | `SETTINGS:MANAGE` |
| Audit | `GET /api/audit-logs` | `AUDIT:VIEW` |
| Hostels & Map | `GET/POST /api/hostels`, `GET /api/hostels/{id}/map`, `POST /api/hostels/buildings`, `POST /api/hostels/floors`, `POST /api/rooms`, `POST /api/beds`, `GET /api/beds/available`, `PATCH /api/beds/{id}/status` | `HOSTEL:VIEW`, `HOSTEL:MANAGE` |
| Allocations | `GET/POST /api/allocations`, `POST /api/allocations/transfer`, `POST /api/allocations/{id}/vacate` | `ALLOCATION:MANAGE` |
| Residents | `GET/POST /api/residents`, `GET /api/residents/me`, `GET/PUT /api/residents/{id}`, `GET /api/residents/{id}/allocations` | `RESIDENT:VIEW`, `RESIDENT:MANAGE`, `RESIDENT:SELF` |
| Attendance | `GET/POST /api/attendance`, `GET /api/attendance/resident/{residentId}` | `ATTENDANCE:MANAGE`, `ATTENDANCE:VIEW` |
| Leaves | `GET/POST /api/leaves`, `POST /api/leaves/{id}/submit`, `POST /api/leaves/{id}/review`, `POST /api/leaves/{id}/cancel` | `LEAVE:APPLY`, `LEAVE:APPROVE`, `LEAVE:VIEW` |
| Outpasses | `GET/POST /api/outpasses`, `POST /api/outpasses/{id}/decision`, `POST /api/outpasses/{id}/verify-exit`, `POST /api/outpasses/{id}/record-return` | `OUTPASS:APPLY`, `OUTPASS:APPROVE`, `OUTPASS:VERIFY_GATE` |
| MessMate | `GET/POST /api/menus`, `GET/POST /api/meals`, `PUT /api/meals/{id}/quantities`, `GET/POST /api/meal-selections`, `GET/PUT /api/meal-selections/preference`, `GET/POST /api/mess-wastage` | `MESS:VIEW`, `MESS:SELECT`, `MESS:MANAGE` |
| Dispensary | `GET/POST /api/medical-visits`, `GET/POST /api/medicines`, `POST /api/medicines/{id}/movements`, `GET /api/medicines/movements` | `MEDICAL:MANAGE`, `MEDICAL:VIEW_SUMMARY` |
| Sports | `GET/POST /api/sports/facilities`, `GET/POST /api/sports/equipment`, `GET/POST /api/sports/teams`, `GET/POST /api/sports/activities`, `POST /api/sports/activities/{id}/participate`, `POST /api/sports/participations/{id}/return-equipment` | `SPORTS:MANAGE`, `SPORTS:PARTICIPATE` |
| Gym & Workouts | `GET/POST/PUT /api/gym/rules`, `POST /api/gym/check-access`, `GET /api/gym/logs`, `GET /api/workouts/exercises`, `GET /api/workouts/programs`, `GET/POST /api/workouts/sessions`, `POST /api/workouts/sessions/{id}/complete`, `GET /api/workouts/progress`, `GET/POST/PATCH /api/workouts/goals` | `GYM:CHECK`, `GYM:MANAGE_RULES`, `WORKOUT:TRACK` |
| Events | `GET/POST /api/events`, `GET/POST /api/registrations`, `POST /api/registrations/{id}/cancel`, `GET/POST /api/events/{id}/attendance` | `EVENT:MANAGE`, `EVENT:REGISTER` |
| Complaints | `GET/POST /api/complaints`, `POST /api/complaints/{id}/assign`, `PATCH /api/complaints/{id}/status`, `POST /api/complaints/{id}/reopen`, `POST /api/complaints/{id}/feedback`, `GET /api/complaints/{id}/history` | `COMPLAINT:CREATE`, `COMPLAINT:MANAGE` |
| Work Orders | `GET/POST /api/work-orders`, `PATCH /api/work-orders/{id}/progress`, `GET /api/work-orders/history` | `WORK_ORDER:MANAGE`, `WORK_ORDER:EXECUTE` |
| Assets | `GET/POST /api/assets`, `GET/POST /api/assets/{id}/movements`, `GET/POST /api/assets/{id}/maintenance` | `ASSET:MANAGE`, `ASSET:VIEW` |
| Utilities | `GET/POST /api/utility-readings/meters`, `GET/POST /api/utility-readings`, `POST /api/utility-readings/{id}/review-anomaly`, `GET /api/utility-readings/expenses` | `UTILITY:MANAGE`, `UTILITY:VIEW` |
| Finance | `GET/POST /api/fees/types`, `GET/POST /api/fees`, `GET/POST /api/payments`, `GET /api/receipts` | `FINANCE:MANAGE`, `FINANCE:VIEW_SUMMARY`, `FINANCE:VIEW_OWN` |
| Notifications | `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `POST /api/notifications/read-all`, `GET/POST/DELETE /api/notices` | `NOTIFICATION:READ`, `NOTICE:PUBLISH` |
| Reports | `GET /api/reports/admin-dashboard`, `GET /api/reports/resident-dashboard` | `REPORT:ADMIN`, `REPORT:DEPT`, `RESIDENT:SELF` |
