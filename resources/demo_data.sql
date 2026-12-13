-- Essential Demo Data
-- Run once after schema.sql and seed.sql on a fresh database.

USE gear_and_ghats;

START TRANSACTION;

-- ============================================================
-- SECTION 1: CORE USERS (1 RIDER, 1 ADMIN, 1 CREATOR)
-- ============================================================

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Aarav Sharma', 'aarav.sharma@gmail.com', 'wnij678', 'RIDER', TRUE, 4, 850);

SET @rider_id = LAST_INSERT_ID();
INSERT INTO riders (user_id, license_no) VALUES (@rider_id, 'DL-01-2023-4412');

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Rajesh Khanna', 'rajesh.admin@gmail.com', 'wnij678', 'ADMIN', TRUE, 10, 5000);

INSERT INTO admins (user_id) VALUES (LAST_INSERT_ID());

INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Vivek Nair', 'vivek.creator@gmail.com', 'wnij678', 'CREATOR', TRUE, 8, 2400);

INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Himalayan Off-Roading', 5, 'APPROVED');

-- ============================================================
-- SECTION 2: PLACEHOLDER COMMUNITY POSTS AND ROUTE REVIEWS
-- ============================================================

INSERT INTO community_posts (user_id, route_id, title, content, image_url, rating)
SELECT
    @rider_id,
    r.route_id,
    CONCAT('Sample review: ', r.title),
    'A wonderful riding experience with beautiful scenery. Make sure to carry essential riding gear and check road conditions before starting your journey.',
    NULL,
    5
FROM routes r
ORDER BY r.route_id
LIMIT 2;

INSERT INTO community_posts (user_id, route_id, title, content, image_url, rating)
VALUES (
           @rider_id,
           NULL,
           'Sample: Essential Gear for Long Rides',
           'Always carry a puncture repair kit, first aid kit, riding gloves, rain gear and sufficient drinking water.',
           NULL,
           NULL
       );

COMMIT;
