-- ============================================================================
-- SMART CAMPUS OS - V4__align_three_hostels.sql
-- Preserves existing hostel IDs (1 & 2) and all resident/allocation/meter FKs,
-- updates display names to official HCST hostel names, and provisions the 3rd
-- hostel (Swami Vivekanand Hall - Junior Boys' Hostel) without creating a 4th.
-- ============================================================================

UPDATE hostels
SET name = 'Vikram Sarabhai Hall',
    hostel_type = 'SENIOR_BOYS',
    address = 'Senior Boys Block — North Campus'
WHERE id = 1;

UPDATE hostels
SET name = 'Kalpana Chawla Hall',
    hostel_type = 'GIRLS',
    address = 'Girls Hostel Block — East Campus'
WHERE id = 2;

INSERT INTO hostels (code, name, hostel_type, address, warden_user_id, total_capacity, status)
SELECT 'H-SVH', 'Swami Vivekanand Hall', 'JUNIOR_BOYS', 'First Year Boys Block — West Campus',
       (SELECT id FROM users WHERE username = 'warden' LIMIT 1), 8, 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM hostels WHERE code = 'H-SVH')
  AND (SELECT COUNT(*) FROM hostels) < 3;

INSERT INTO buildings (hostel_id, code, name, total_floors, status)
SELECT h.id, 'B-SV1', 'Junior Wing', 1, 'ACTIVE'
FROM hostels h
WHERE h.code = 'H-SVH'
  AND NOT EXISTS (SELECT 1 FROM buildings b WHERE b.hostel_id = h.id);

INSERT INTO floors (building_id, floor_number, name, status)
SELECT b.id, 1, 'Ground Floor', 'ACTIVE'
FROM buildings b
JOIN hostels h ON b.hostel_id = h.id
WHERE h.code = 'H-SVH'
  AND NOT EXISTS (SELECT 1 FROM floors f WHERE f.building_id = b.id);

INSERT INTO rooms (floor_id, room_number, room_type, capacity, amenities, status)
SELECT f.id, rnum, 'DOUBLE', 2, 'Wi-Fi, Study Desk, Fan, Wardrobe', 'ACTIVE'
FROM floors f
JOIN buildings b ON f.building_id = b.id
JOIN hostels h ON b.hostel_id = h.id
JOIN (
    SELECT 'SV-101' AS rnum UNION ALL
    SELECT 'SV-102' UNION ALL
    SELECT 'SV-103' UNION ALL
    SELECT 'SV-104'
) nums
WHERE h.code = 'H-SVH'
  AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.floor_id = f.id AND r.room_number = nums.rnum);

INSERT INTO beds (room_id, bed_number, status)
SELECT r.id, bnum, 'AVAILABLE'
FROM rooms r
JOIN floors f ON r.floor_id = f.id
JOIN buildings b ON f.building_id = b.id
JOIN hostels h ON b.hostel_id = h.id
JOIN (SELECT 'B1' AS bnum UNION ALL SELECT 'B2' AS bnum) bednums
WHERE h.code = 'H-SVH'
  AND NOT EXISTS (SELECT 1 FROM beds bd WHERE bd.room_id = r.id AND bd.bed_number = bednums.bnum);
