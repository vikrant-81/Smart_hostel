-- ============================================================================
-- SMART CAMPUS OS - V2__seed_rbac_and_rules.sql
-- Seeds canonical RBAC roles, permissions, role-permission mappings,
-- configurable institutional rules, Gym access rules, Exercise library,
-- and Workout Programs.
-- ============================================================================

INSERT INTO roles (code, name, description, system_role) VALUES
('SUPER_ADMIN', 'Super Admin', 'Global configuration, role setup, platform-wide oversight and high-level reporting', TRUE),
('HOSTEL_ADMIN', 'Hostel Admin', 'Hostel operations, resident administration, operational reporting and configuration', TRUE),
('WARDEN', 'Warden', 'Resident supervision, room allocation oversight, attendance, leave and outpass decisions', TRUE),
('RESIDENT', 'Student / Resident', 'Own profile, room details, meal selection, attendance, leave, outpass, complaints, facilities and fees', TRUE),
('MESS_MANAGER', 'Mess Manager', 'Menu, meal counts, meal deadlines, mess staff workflows and wastage records', TRUE),
('MEDICAL_STAFF', 'Medical Staff', 'Authorized medical visits, prescriptions, medical history and medicine inventory', TRUE),
('SECURITY_STAFF', 'Security Staff', 'Entry/exit checks and outpass verification using approved records', TRUE),
('MAINTENANCE_STAFF', 'Maintenance Staff', 'Assigned work orders, repair updates and completion records', TRUE),
('SPORTS_GYM_STAFF', 'Sports / Gym Staff', 'Facilities, equipment, activities, gym access support and training workflows', TRUE),
('INVENTORY_MANAGER', 'Inventory Manager', 'Asset records, issue/return, condition, location and stock movement', TRUE),
('FINANCE_STAFF', 'Finance Staff', 'Authorized fee records, verified payment recording, receipts and financial reports', TRUE);

INSERT INTO permissions (code, module, action, description) VALUES
('USER:MANAGE', 'AUTH', 'MANAGE', 'Create, update, enable/disable users and assign roles'),
('ROLE:MANAGE', 'AUTH', 'MANAGE', 'Configure roles and permission mappings'),
('SETTINGS:MANAGE', 'SETTINGS', 'MANAGE', 'Configure institutional policies and system settings'),
('AUDIT:VIEW', 'AUDIT', 'VIEW', 'View system audit logs'),
('HOSTEL:MANAGE', 'HOSTEL', 'MANAGE', 'Create and manage hostels, buildings, floors, rooms and beds'),
('HOSTEL:VIEW', 'HOSTEL', 'VIEW', 'View hostel hierarchy and occupancy'),
('RESIDENT:MANAGE', 'RESIDENT', 'MANAGE', 'Create and update resident profiles'),
('RESIDENT:VIEW', 'RESIDENT', 'VIEW', 'View resident profiles'),
('RESIDENT:SELF', 'RESIDENT', 'SELF', 'View own resident profile and service history'),
('ALLOCATION:MANAGE', 'HOSTEL', 'ALLOCATE', 'Allocate, transfer and vacate resident beds'),
('ATTENDANCE:MANAGE', 'ATTENDANCE', 'MANAGE', 'Mark and update resident attendance'),
('ATTENDANCE:VIEW', 'ATTENDANCE', 'VIEW', 'View attendance records and reports'),
('LEAVE:APPLY', 'LEAVE', 'APPLY', 'Submit and cancel own leave requests'),
('LEAVE:APPROVE', 'LEAVE', 'APPROVE', 'Review, approve and reject leave requests'),
('LEAVE:VIEW', 'LEAVE', 'VIEW', 'View leave requests'),
('OUTPASS:APPLY', 'OUTPASS', 'APPLY', 'Submit own outpass requests'),
('OUTPASS:APPROVE', 'OUTPASS', 'APPROVE', 'Approve or reject outpass requests'),
('OUTPASS:VERIFY_GATE', 'OUTPASS', 'VERIFY', 'Verify approved outpasses and record exit/return times'),
('MESS:MANAGE', 'MESS', 'MANAGE', 'Manage menus, meal counts, deadlines, staff override and wastage'),
('MESS:SELECT', 'MESS', 'SELECT', 'View menus, set dietary preference and select meals'),
('MESS:VIEW', 'MESS', 'VIEW', 'View menus, meal counts and mess reports'),
('MEDICAL:MANAGE', 'MEDICAL', 'MANAGE', 'Record medical visits, prescriptions and manage medicine stock'),
('MEDICAL:VIEW_SUMMARY', 'MEDICAL', 'VIEW_SUMMARY', 'View own permitted medical summary'),
('SPORTS:MANAGE', 'SPORTS', 'MANAGE', 'Manage sports facilities, equipment, teams and activities'),
('SPORTS:PARTICIPATE', 'SPORTS', 'PARTICIPATE', 'View sports schedules and participate in activities'),
('GYM:CHECK', 'GYM', 'CHECK', 'Evaluate gym eligibility and view gym logs'),
('GYM:MANAGE_RULES', 'GYM', 'MANAGE_RULES', 'Configure gym access rules and monitor access logs'),
('WORKOUT:TRACK', 'GYM', 'WORKOUT', 'Access exercise library, programs and log workout sessions'),
('EVENT:MANAGE', 'EVENT', 'MANAGE', 'Create events, manage capacity, participants and event attendance'),
('EVENT:REGISTER', 'EVENT', 'REGISTER', 'Browse events and manage own event registration'),
('COMPLAINT:CREATE', 'COMPLAINT', 'CREATE', 'Submit complaints, reopen if unresolved and submit feedback'),
('COMPLAINT:MANAGE', 'COMPLAINT', 'MANAGE', 'Triage, assign, resolve and close complaints'),
('WORK_ORDER:MANAGE', 'MAINTENANCE', 'MANAGE', 'Create and assign corrective/preventive work orders'),
('WORK_ORDER:EXECUTE', 'MAINTENANCE', 'EXECUTE', 'Update assigned work order progress, parts/cost and completion'),
('ASSET:MANAGE', 'ASSET', 'MANAGE', 'Manage assets, issue/return movements, maintenance and retirement'),
('ASSET:VIEW', 'ASSET', 'VIEW', 'View asset inventory'),
('UTILITY:MANAGE', 'UTILITY', 'MANAGE', 'Manage utility meters, readings, expenses and anomaly reviews'),
('UTILITY:VIEW', 'UTILITY', 'VIEW', 'View utility consumption trends'),
('FINANCE:MANAGE', 'FINANCE', 'MANAGE', 'Manage fee types, fee records, verified payments and receipts'),
('FINANCE:VIEW_OWN', 'FINANCE', 'VIEW_OWN', 'View own fee records, payment history and receipts'),
('FINANCE:VIEW_SUMMARY', 'FINANCE', 'VIEW_SUMMARY', 'View aggregate financial summaries'),
('NOTICE:PUBLISH', 'NOTIFICATION', 'PUBLISH', 'Publish hostel and department notices'),
('NOTIFICATION:READ', 'NOTIFICATION', 'READ', 'Read own notifications and notices'),
('REPORT:ADMIN', 'REPORT', 'ADMIN', 'View executive admin dashboards and analytics'),
('REPORT:DEPT', 'REPORT', 'DEPT', 'View department-scoped dashboards and reports');

-- Assign ALL permissions except unverified overrides to SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'SUPER_ADMIN';

-- HOSTEL_ADMIN (strictly excludes MEDICAL:MANAGE to protect sensitive medical data)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'USER:MANAGE','AUDIT:VIEW','HOSTEL:MANAGE','HOSTEL:VIEW','RESIDENT:MANAGE','RESIDENT:VIEW',
    'ALLOCATION:MANAGE','ATTENDANCE:MANAGE','ATTENDANCE:VIEW','LEAVE:APPROVE','LEAVE:VIEW',
    'OUTPASS:APPROVE','MESS:VIEW','SPORTS:MANAGE','GYM:MANAGE_RULES','GYM:CHECK',
    'EVENT:MANAGE','COMPLAINT:MANAGE','WORK_ORDER:MANAGE','ASSET:MANAGE','ASSET:VIEW',
    'UTILITY:MANAGE','UTILITY:VIEW','FINANCE:VIEW_SUMMARY','NOTICE:PUBLISH','NOTIFICATION:READ',
    'REPORT:ADMIN','REPORT:DEPT'
) WHERE r.code = 'HOSTEL_ADMIN';

-- WARDEN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'HOSTEL:VIEW','RESIDENT:VIEW','ALLOCATION:MANAGE','ATTENDANCE:MANAGE','ATTENDANCE:VIEW',
    'LEAVE:APPROVE','LEAVE:VIEW','OUTPASS:APPROVE','MESS:VIEW','EVENT:MANAGE',
    'COMPLAINT:MANAGE','WORK_ORDER:MANAGE','ASSET:VIEW','UTILITY:VIEW','FINANCE:VIEW_SUMMARY',
    'NOTICE:PUBLISH','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'WARDEN';

-- RESIDENT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'HOSTEL:VIEW','RESIDENT:SELF','ATTENDANCE:VIEW','LEAVE:APPLY','LEAVE:VIEW',
    'OUTPASS:APPLY','MESS:SELECT','MESS:VIEW','MEDICAL:VIEW_SUMMARY','SPORTS:PARTICIPATE',
    'GYM:CHECK','WORKOUT:TRACK','EVENT:REGISTER','COMPLAINT:CREATE','FINANCE:VIEW_OWN',
    'NOTIFICATION:READ'
) WHERE r.code = 'RESIDENT';

-- MESS_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'MESS:MANAGE','MESS:VIEW','ASSET:VIEW','COMPLAINT:MANAGE','NOTICE:PUBLISH','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'MESS_MANAGER';

-- MEDICAL_STAFF
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'RESIDENT:VIEW','MEDICAL:MANAGE','MEDICAL:VIEW_SUMMARY','NOTICE:PUBLISH','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'MEDICAL_STAFF';

-- SECURITY_STAFF (Strictly cannot approve/reject leave or outpass; can only verify approved outpasses/leaves)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'RESIDENT:VIEW','LEAVE:VIEW','OUTPASS:VERIFY_GATE','ATTENDANCE:VIEW','GYM:CHECK','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'SECURITY_STAFF';

-- MAINTENANCE_STAFF
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'HOSTEL:VIEW','COMPLAINT:MANAGE','WORK_ORDER:EXECUTE','ASSET:VIEW','UTILITY:MANAGE','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'MAINTENANCE_STAFF';

-- SPORTS_GYM_STAFF
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'RESIDENT:VIEW','SPORTS:MANAGE','SPORTS:PARTICIPATE','GYM:CHECK','GYM:MANAGE_RULES',
    'WORKOUT:TRACK','EVENT:MANAGE','ASSET:VIEW','NOTICE:PUBLISH','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'SPORTS_GYM_STAFF';

-- INVENTORY_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'HOSTEL:VIEW','ASSET:MANAGE','ASSET:VIEW','WORK_ORDER:MANAGE','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'INVENTORY_MANAGER';

-- FINANCE_STAFF
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'RESIDENT:VIEW','FINANCE:MANAGE','FINANCE:VIEW_SUMMARY','UTILITY:VIEW','NOTICE:PUBLISH','NOTIFICATION:READ','REPORT:DEPT'
) WHERE r.code = 'FINANCE_STAFF';

-- INSTITUTIONAL CONFIGURABLE POLICIES (Approved User Defaults)
INSERT INTO system_settings (setting_key, setting_value, category, description) VALUES
('gym.end_time_exclusive', 'true', 'GYM', 'Whether gym time-window end time is exclusive (start <= t < end)'),
('event.default_capacity_policy', 'BLOCK', 'EVENT', 'Default full-capacity policy for events: BLOCK or WAITLIST'),
('mess.allow_staff_override_after_deadline', 'true', 'MESS', 'Reject resident selection after deadline while allowing Mess Manager override'),
('medical.resident_summary_visible', 'true', 'MEDICAL', 'Allow residents to view their own visit & prescription summaries (excludes internal clinical notes)'),
('complaint.allow_reopen', 'true', 'COMPLAINT', 'Allow residents to reopen resolved/closed complaints if issue persists'),
('medical.expiry_alert_days', '30', 'MEDICAL', 'Days before expiry to flag medicine stock alerts'),
('utility.anomaly_multiplier', '1.5', 'UTILITY', 'Consumption multiplier over trailing average that triggers abnormal usage alert');

-- DEFAULT GYM ACCESS RULES (Report Table 4.2 & Appendix C)
INSERT INTO gym_access_rules (rule_name, start_time, end_time, end_time_exclusive, eligible_years, active, description) VALUES
('Morning Access (All Years)', '06:00:00', '08:00:00', TRUE, '1,2,3,4', TRUE, 'Free morning hostel gym slot open to 1st, 2nd, 3rd and 4th year residents'),
('Evening Access (Senior Years)', '17:00:00', '20:00:00', TRUE, '2,3,4', TRUE, 'Free evening hostel gym slot open to 2nd, 3rd and 4th year residents only (1st year restricted)');

-- EXERCISE LIBRARY (All 9 Report Categories: Chest, Back, Shoulders, Arms, Legs, Core, Cardio, Mobility, Stretching)
INSERT INTO exercises (name, category, difficulty, equipment, instructions) VALUES
('Barbell Bench Press', 'CHEST', 'INTERMEDIATE', 'Barbell & Bench', 'Lie flat on bench, grip bar slightly wider than shoulders, lower to mid-chest under control and press up.'),
('Push-Ups', 'CHEST', 'BEGINNER', 'Bodyweight', 'Maintain rigid plank line from head to heels, lower chest near floor, press back to full extension.'),
('Pull-Ups', 'BACK', 'INTERMEDIATE', 'Pull-Up Bar', 'Grip bar shoulder-width overhand, depress scapulae, pull chest toward bar and lower slowly.'),
('Seated Cable Row', 'BACK', 'BEGINNER', 'Cable Machine', 'Keep spine neutral, pull handle toward lower ribs squeezing shoulder blades together.'),
('Overhead Dumbbell Press', 'SHOULDERS', 'INTERMEDIATE', 'Dumbbells', 'Brace core, press dumbbells overhead from shoulder level without arching lower back.'),
('Lateral Raises', 'SHOULDERS', 'BEGINNER', 'Dumbbells', 'Raise dumbbells out to sides until parallel to floor with soft elbow bend.'),
('Dumbbell Bicep Curls', 'ARMS', 'BEGINNER', 'Dumbbells', 'Keep elbows pinned at sides, curl weights smoothly and lower with control.'),
('Tricep Rope Pushdowns', 'ARMS', 'BEGINNER', 'Cable Machine', 'Keep upper arms stationary, extend elbows fully and split rope at bottom.'),
('Barbell Back Squat', 'LEGS', 'INTERMEDIATE', 'Barbell & Rack', 'Brace core, sit back and down until thighs are parallel, drive through mid-foot to stand.'),
('Bodyweight Lunges', 'LEGS', 'BEGINNER', 'Bodyweight', 'Step forward into 90-90 knee angles keeping torso upright, push back to start.'),
('Plank Hold', 'CORE', 'BEGINNER', 'Exercise Mat', 'Support body on forearms and toes, keep glutes and abs engaged without sagging hips.'),
('Hanging Leg Raises', 'CORE', 'ADVANCED', 'Pull-Up Bar', 'Hang with straight arms, raise legs toward 90 degrees or higher without swinging.'),
('Treadmill Interval Run', 'CARDIO', 'INTERMEDIATE', 'Treadmill', 'Alternate 60s brisk pace with 60s recovery jog for cardiovascular conditioning.'),
('Jumping Jacks', 'CARDIO', 'BEGINNER', 'Bodyweight', 'Jump feet wide while raising arms overhead, return rhythmically at steady cadence.'),
('Hip 90/90 Flow', 'MOBILITY', 'BEGINNER', 'Exercise Mat', 'Rotate hips smoothly side-to-side from seated 90/90 position to improve internal/external rotation.'),
('Thoracic Openers', 'MOBILITY', 'BEGINNER', 'Foam Roller / Mat', 'Lie on side with knees bent, sweep top arm open to mobilize upper spine.'),
('Hamstring Static Stretch', 'STRETCHING', 'BEGINNER', 'Exercise Mat', 'Extend one leg forward with straight spine and hinge gently from hips for 30s per side.'),
('Chest Doorway Stretch', 'STRETCHING', 'BEGINNER', 'None', 'Place forearm on frame at 90 degrees and lean gently forward to open pectorals.');

-- WORKOUT PROGRAMS (All 9 Report Program Types)
INSERT INTO workout_programs (name, program_type, difficulty, duration_weeks, days_per_week, description, template_exercises_json) VALUES
('Campus Starter Foundation', 'BEGINNER_FITNESS', 'BEGINNER', 4, 3, 'Foundational movement mechanics, bodyweight strength and light cardio for beginners.', '["Push-Ups","Seated Cable Row","Bodyweight Lunges","Plank Hold","Jumping Jacks"]'),
('5x5 Iron Strength', 'STRENGTH', 'INTERMEDIATE', 8, 3, 'Compound barbell progression focused on maximal strength in squat, press and pull.', '["Barbell Back Squat","Barbell Bench Press","Pull-Ups","Overhead Dumbbell Press"]'),
('Hypertrophy Builder', 'MUSCLE_BUILDING', 'INTERMEDIATE', 8, 4, 'Structured volume split targeting balanced muscular growth across major groups.', '["Barbell Bench Press","Pull-Ups","Lateral Raises","Dumbbell Bicep Curls","Barbell Back Squat"]'),
('Stamina & Engine', 'ENDURANCE', 'BEGINNER', 6, 4, 'High-rep circuits and interval cardio to elevate aerobic and muscular endurance.', '["Treadmill Interval Run","Jumping Jacks","Bodyweight Lunges","Plank Hold"]'),
('Metabolic Fat Burn', 'FAT_LOSS', 'INTERMEDIATE', 6, 4, 'High-density compound sets paired with interval conditioning.', '["Push-Ups","Bodyweight Lunges","Treadmill Interval Run","Plank Hold"]'),
('Total Body Express', 'FULL_BODY', 'BEGINNER', 4, 3, 'Hit every major muscle group in efficient 45-minute full-body sessions.', '["Barbell Back Squat","Push-Ups","Seated Cable Row","Overhead Dumbbell Press","Plank Hold"]'),
('Upper / Lower Split', 'UPPER_LOWER', 'INTERMEDIATE', 6, 4, 'Alternating upper-body push/pull days and lower-body/core strength days.', '["Barbell Bench Press","Pull-Ups","Barbell Back Squat","Hanging Leg Raises"]'),
('Push-Pull-Legs Classic', 'PUSH_PULL_LEGS', 'ADVANCED', 8, 6, 'Classic 6-day push, pull and legs split for experienced lifters.', '["Barbell Bench Press","Overhead Dumbbell Press","Tricep Rope Pushdowns","Pull-Ups","Barbell Back Squat"]'),
('Hostel Room Bodyweight', 'NO_EQUIPMENT', 'BEGINNER', 4, 4, 'Zero-equipment training routine usable anywhere without gym machines.', '["Push-Ups","Bodyweight Lunges","Plank Hold","Jumping Jacks","Hip 90/90 Flow"]');
