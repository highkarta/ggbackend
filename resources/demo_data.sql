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

-- ============================================================
-- SECTION 3: DEFAULT CREATOR ROUTE SUBMISSIONS
-- ============================================================

-- Resolve default Creator and Admin accounts

SET @vivek_id = (
    SELECT user_id
    FROM users
    WHERE email = 'vivek.creator@gmail.com'
      AND role = 'CREATOR'
);

SET @sneha_id = (
    SELECT user_id
    FROM users
    WHERE email = 'sneha.creator@gmail.com'
      AND role = 'CREATOR'
);

SET @arjun_id = (
    SELECT user_id
    FROM users
    WHERE email = 'arjun.creator@gmail.com'
      AND role = 'CREATOR'
);

SET @admin_id = (
    SELECT user_id
    FROM users
    WHERE email = 'rajesh.admin@gmail.com'
      AND role = 'ADMIN'
);


-- ============================================================
-- 1. Vivek Nair - Himalayan Mountain Expedition
-- Status: Pending
-- ============================================================

INSERT INTO route_submissions (
    creator_user_id,
    title,
    description,
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    approval_status
)
VALUES (
    @vivek_id,
    'Himalayan Mountain Expedition',
    'An adventurous motorcycle journey through Himalayan
     valleys, mountain passes and scenic landscapes.',
    'Advanced',
    'Mountain',
    420,
    3200,
    '12-14 hrs',
    'May - October',
    (
        SELECT image_url
        FROM routes
        WHERE route_id = 'route-1'
    ),
    'pending'
);

SET @submission_id = LAST_INSERT_ID();

INSERT INTO route_submission_waypoints (
    submission_id,
    sort_order,
    name,
    latitude,
    longitude,
    description,
    type,
    visit_time
)
VALUES
(
    @submission_id, 1,
    'Pangong Lake',
    33.759500, 78.667400,
    'Scenic high-altitude lake.',
    'Lake', '1 hour'
),
(
    @submission_id, 2,
    'Nubra Valley',
    34.685300, 77.564400,
    'Mountain valley and sand dunes.',
    'Valley', '2 hours'
),
(
    @submission_id, 3,
    'Thiksey Monastery',
    34.057800, 77.667500,
    'Historic hilltop monastery.',
    'Monastery', '45 minutes'
);


-- ============================================================
-- 2. Vivek Nair - Manali to Leh Highway
-- Status: Approved
-- Linked to existing published route-3
-- ============================================================

INSERT INTO route_submissions (
    creator_user_id,
    title,
    description,
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    approval_status,
    admin_feedback,
    reviewed_by,
    reviewed_at,
    published_route_id
)
SELECT
    @vivek_id,
    title,
    'A challenging Himalayan motorcycle journey
     through mountain passes and remote valleys.',
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    'approved',
    'Route reviewed and approved for publication.',
    @admin_id,
    CURRENT_TIMESTAMP,
    route_id
FROM routes
WHERE route_id = 'route-3';

SET @submission_id = LAST_INSERT_ID();

INSERT INTO route_submission_waypoints (
    submission_id,
    sort_order,
    name,
    latitude,
    longitude,
    description,
    type,
    visit_time
)
VALUES
(
    @submission_id, 1,
    'Sissu',
    32.484000, 77.160600,
    'Mountain village surrounded by waterfalls.',
    'Village', '45 minutes'
),
(
    @submission_id, 2,
    'Jispa',
    32.646500, 77.168400,
    'Peaceful riverside stop.',
    'Riverside stop', '1 hour'
),
(
    @submission_id, 3,
    'More Plains',
    33.300000, 78.000000,
    'Expansive high-altitude plateau.',
    'High-altitude landscape', '30 minutes'
);


-- ============================================================
-- 3. Sneha Kulkarni - Western Ghats Scenic Ride
-- Status: Pending
-- ============================================================

INSERT INTO route_submissions (
    creator_user_id,
    title,
    description,
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    approval_status
)
VALUES (
    @sneha_id,
    'Western Ghats Scenic Ride',
    'A scenic motorcycle journey through tea plantations,
     forest roads and winding mountain roads.',
    'Intermediate',
    'Paved',
    280,
    1400,
    '7-8 hrs',
    'October - March',
    (
        SELECT image_url
        FROM routes
        WHERE route_id = 'route-7'
    ),
    'pending'
);

SET @submission_id = LAST_INSERT_ID();

INSERT INTO route_submission_waypoints (
    submission_id,
    sort_order,
    name,
    latitude,
    longitude,
    description,
    type,
    visit_time
)
VALUES
(
    @submission_id, 1,
    'Aliyar Dam',
    10.478000, 76.973000,
    'Scenic reservoir near the foothills.',
    'Dam', '45 minutes'
),
(
    @submission_id, 2,
    'Valparai Tea Estates',
    10.326000, 76.951000,
    'Green tea estates and mountain roads.',
    'Tea plantation', '1 hour'
),
(
    @submission_id, 3,
    'Loam''s View Point',
    10.465000, 76.973000,
    'View of the surrounding hills.',
    'Viewpoint', '30 minutes'
);


-- ============================================================
-- 4. Sneha Kulkarni - Munnar Tea Gardens
-- Status: Approved
-- Linked to existing published route-5
-- ============================================================

INSERT INTO route_submissions (
    creator_user_id,
    title,
    description,
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    approval_status,
    admin_feedback,
    reviewed_by,
    reviewed_at,
    published_route_id
)
SELECT
    @sneha_id,
    title,
    'A relaxing motorcycle journey through Munnar
     tea gardens and scenic hill stations.',
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    'approved',
    'Route details and waypoints verified.',
    @admin_id,
    CURRENT_TIMESTAMP,
    route_id
FROM routes
WHERE route_id = 'route-5';

SET @submission_id = LAST_INSERT_ID();

INSERT INTO route_submission_waypoints (
    submission_id,
    sort_order,
    name,
    latitude,
    longitude,
    description,
    type,
    visit_time
)
VALUES
(
    @submission_id, 1,
    'Tea Museum',
    10.089200, 77.059700,
    'Discover the history of tea production.',
    'Museum', '1 hour'
),
(
    @submission_id, 2,
    'Mattupetty Dam',
    10.105000, 77.126800,
    'Reservoir surrounded by green hills.',
    'Lake and dam', '45 minutes'
),
(
    @submission_id, 3,
    'Top Station',
    10.126200, 77.248600,
    'Panoramic views of the Western Ghats.',
    'Viewpoint', '1 hour'
);


-- ============================================================
-- 5. Arjun Gill - Rajasthan Desert Adventure
-- Status: Rejected
-- ============================================================

INSERT INTO route_submissions (
    creator_user_id,
    title,
    description,
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    approval_status,
    admin_feedback,
    reviewed_by,
    reviewed_at
)
VALUES (
    @arjun_id,
    'Rajasthan Desert Adventure',
    'A motorcycle expedition through desert landscapes,
     historic forts and traditional villages.',
    'Advanced',
    'Off-Road',
    350,
    300,
    '8-10 hrs',
    'November - February',
    (
        SELECT image_url
        FROM routes
        WHERE route_id = 'route-8'
    ),
    'rejected',
    'Please provide additional road safety information
     and emergency fuel stops.',
    @admin_id,
    CURRENT_TIMESTAMP
);

SET @submission_id = LAST_INSERT_ID();

INSERT INTO route_submission_waypoints (
    submission_id,
    sort_order,
    name,
    latitude,
    longitude,
    description,
    type,
    visit_time
)
VALUES
(
    @submission_id, 1,
    'Jaisalmer Fort',
    26.912400, 70.912100,
    'Historic desert fort.',
    'Historic fort', '1 hour'
),
(
    @submission_id, 2,
    'Sam Sand Dunes',
    26.829000, 70.514000,
    'Desert landscapes and sand dunes.',
    'Desert', '2 hours'
),
(
    @submission_id, 3,
    'Kuldhara Village',
    26.866000, 70.785000,
    'Historic abandoned village.',
    'Heritage town', '45 minutes'
);


-- ============================================================
-- 6. Arjun Gill - Konkan Coastal Ride
-- Status: Pending
-- ============================================================

INSERT INTO route_submissions (
    creator_user_id,
    title,
    description,
    difficulty,
    terrain,
    distance_km,
    elevation_gain_m,
    est_time,
    best_season,
    image_url,
    approval_status
)
VALUES (
    @arjun_id,
    'Konkan Coastal Ride',
    'A scenic coastal motorcycle ride featuring beaches,
     historic forts and peaceful seaside villages.',
    'Intermediate',
    'Coastal',
    320,
    600,
    '8-9 hrs',
    'November - February',
    (
        SELECT image_url
        FROM routes
        WHERE route_id = 'route-10'
    ),
    'pending'
);

SET @submission_id = LAST_INSERT_ID();

INSERT INTO route_submission_waypoints (
    submission_id,
    sort_order,
    name,
    latitude,
    longitude,
    description,
    type,
    visit_time
)
VALUES
(
    @submission_id, 1,
    'Ganpatipule Beach',
    17.144800, 73.266600,
    'Scenic sandy beach.',
    'Beach', '1 hour'
),
(
    @submission_id, 2,
    'Sindhudurg Fort',
    16.041000, 73.463000,
    'Historic sea fort.',
    'Historic fort', '2 hours'
),
(
    @submission_id, 3,
    'Tarkarli Beach',
    16.015000, 73.513000,
    'Peaceful coastal destination.',
    'Beach', '1 hour'
);


COMMIT;

-- ============================================================
-- END OF DEMO DATA
-- ============================================================