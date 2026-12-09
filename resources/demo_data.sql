-- ============================================================
-- GEAR & GHATS
-- Optional Development Demo Data
-- ============================================================
-- Run after schema.sql and seed.sql.
-- Run only once on a fresh development database.
-- Contains shared development credentials.
-- Do not execute in production.
-- ============================================================

USE gear_and_ghats;

START TRANSACTION;

-- ============================================================
-- SECTION 1: DEFAULT USERS AND ROLE PROFILES
-- ============================================================

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Aarav Sharma', 'aarav.sharma@gmail.com', 'wnij678', 'RIDER', TRUE, 4, 850);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'DL-01-2023-4412');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Rohan Verma', 'rohan.verma@gmail.com', 'wnij678', 'RIDER', TRUE, 3, 620);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'HR-26-2022-8891');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Kabir Malhotra', 'kabir.malhotra@gmail.com', 'wnij678', 'RIDER', TRUE, 6, 1450);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'PB-10-2021-3305');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Vikram Singh', 'vikram.singh@gmail.com', 'wnij678', 'RIDER', TRUE, 5, 1120);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'RJ-14-2020-7741');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Aditya Nair', 'aditya.nair@gmail.com', 'wnij678', 'RIDER', TRUE, 2, 340);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'KL-07-2024-5120');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Siddharth Joshi', 'siddharth.joshi@gmail.com', 'wnij678', 'RIDER', TRUE, 7, 1980);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'MH-12-2019-9043');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Arjun Mehta', 'arjun.mehta@gmail.com', 'wnij678', 'RIDER', TRUE, 4, 910);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'GJ-01-2022-6618');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Devansh Kapoor', 'devansh.kapoor@gmail.com', 'wnij678', 'RIDER', TRUE, 1, 120);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'CH-01-2025-2190');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Pranav Kulkarni', 'pranav.kulkarni@gmail.com', 'wnij678', 'RIDER', TRUE, 5, 1280);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'MH-02-2021-5572');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Nikhil Reddy', 'nikhil.reddy@gmail.com', 'wnij678', 'RIDER', TRUE, 3, 540);

INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'TS-09-2023-8324');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Rajesh Khanna', 'rajesh.admin@gmail.com', 'wnij678', 'ADMIN', TRUE, 10, 5000);

INSERT INTO admins (user_id) VALUES (LAST_INSERT_ID());

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Priya Menon', 'priya.admin@gmail.com', 'wnij678', 'ADMIN', TRUE, 10, 4800);

INSERT INTO admins (user_id) VALUES (LAST_INSERT_ID());

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Vivek Nair', 'vivek.creator@gmail.com', 'wnij678', 'CREATOR', TRUE, 8, 2400);

INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Himalayan Off-Roading', 5, 'APPROVED');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Sneha Kulkarni', 'sneha.creator@gmail.com', 'wnij678', 'CREATOR', TRUE, 7, 1950);

INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Western Ghats Touring', 4, 'APPROVED');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Arjun Gill', 'arjun.creator@gmail.com', 'wnij678', 'CREATOR', TRUE, 6, 1600);

INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Desert & Coastal Rides', 6, 'APPLIED');

-- ============================================================
-- SECTION 2: SAMPLE COMMUNITY POSTS AND ROUTE REVIEWS
-- ============================================================

INSERT INTO community_posts
(user_id, route_id, title, content, image_url, rating)
SELECT
    u.user_id,
    r.route_id,
    CONCAT('Sample review: ', r.title),
    'A wonderful riding experience with beautiful scenery.
    Make sure to carry essential riding gear and check
    road conditions before starting your journey.',
    NULL,
    5
FROM routes r
CROSS JOIN (
    SELECT user_id
    FROM users
    WHERE is_active = TRUE
    ORDER BY user_id
    LIMIT 1
) u
ORDER BY r.route_id
LIMIT 3;

INSERT INTO community_posts
(user_id, route_id, title, content, image_url, rating)
SELECT
    u.user_id,
    NULL,
    p.title,
    p.content,
    NULL,
    NULL
FROM (
    SELECT user_id
    FROM users
    WHERE is_active = TRUE
    ORDER BY user_id
    LIMIT 1
) u
CROSS JOIN (
    SELECT
        'Sample: Essential Gear for Long Rides' AS title,
        'Always carry a puncture repair kit, first aid kit,
        riding gloves, rain gear and sufficient drinking water.'
        AS content

    UNION ALL

    SELECT
        'Sample: Planning a Weekend Ride',
        'Looking for scenic routes for a weekend motorcycle
        trip. Any recommendations from fellow riders?'

    UNION ALL

    SELECT
        'Sample: Motorcycle Maintenance Tips',
        'Check tyre pressure, chain lubrication, engine oil
        and brakes before every long-distance ride.'
) p;

COMMIT;

-- ============================================================
-- END OF DEMO DATA
-- ============================================================