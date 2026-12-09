
CREATE DATABASE IF NOT EXISTS gear_and_ghats;
USE gear_and_ghats;

-- 1. Users Table (Base table for Rider, Admin, Creator)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('RIDERS', 'CREATORS', 'ADMINS') NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    level INT DEFAULT 1,
    exp_points INT DEFAULT 0
);

-- 2. Riders Table (Extends User)
CREATE TABLE IF NOT EXISTS riders (
    rider_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    license_no VARCHAR(50) UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Routes Table
DROP TABLE IF EXISTS routes;

CREATE TABLE IF NOT EXISTS routes (
    route_id VARCHAR(50) PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    image_url VARCHAR(500),
    riders_count INT DEFAULT 0,
    difficulty ENUM('Easy', 'Intermediate', 'Advanced', 'Expert') NOT NULL,
    terrain VARCHAR(50),
    distance_km DOUBLE,
    elevation_gain_m DOUBLE,
    est_time VARCHAR(50),
    rating DOUBLE,
    best_season VARCHAR(50)
);

-- 4. Bikes Table
CREATE TABLE IF NOT EXISTS bikes (
    bike_id INT AUTO_INCREMENT PRIMARY KEY,
    brand VARCHAR(50) NOT NULL,
    model VARCHAR(50) NOT NULL,
    displacement INT,
    custom_details TEXT
);

INSERT INTO routes (route_id, title, image_url, riders_count, difficulty, terrain, distance_km, elevation_gain_m, est_time, rating, best_season) VALUES
('route-1', 'Ladakh Circuit', 'https://images.unsplash.com/photo-1581793745862-99fde7fa73d2?auto=format&fit=crop&w=800&q=80', 7989, 'Advanced', 'Mountain', 720, 3500, '18-20 hrs', 4.8, 'May – Oct'),
('route-2', 'Nilgiri Pass', 'https://images.unsplash.com/photo-1776601797809-bedcb814c290?auto=format&fit=crop&w=800&q=80', 3210, 'Intermediate', 'Gravel', 2650, 2200, '50-52 hrs', 4.6, 'Oct – Mar'),
('route-3', 'Manali to Leh Highway', 'https://images.unsplash.com/photo-1626621341517-bbf3d9990a23?auto=format&fit=crop&w=800&q=80', 12450, 'Expert', 'Mountain', 700, 4500, '16-18 hrs', 4.9, 'Jun – Sep'),
('route-4', 'Spiti Valley Loop', 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=800&q=80', 5820, 'Advanced', 'Off-Road', 500, 3800, '14-16 hrs', 4.8, 'Jun – Oct'),
('route-5', 'Munnar Tea Gardens', 'https://images.unsplash.com/photo-1596895111956-bf1cf0599ce5?auto=format&fit=crop&w=800&q=80', 8940, 'Easy', 'Paved', 2600, 1600, '48-50 hrs', 4.7, 'Sep – Mar'),
('route-6', 'Zuluk Silk Route', 'https://images.unsplash.com/photo-1544735716-392fe2489ffa?auto=format&fit=crop&w=800&q=80', 2110, 'Intermediate', 'Mountain', 1550, 2800, '32-34 hrs', 4.8, 'Aug – Nov'),
('route-7', 'Valparai 40 Hairpins', 'https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?auto=format&fit=crop&w=800&q=80', 4630, 'Intermediate', 'Paved', 2700, 1100, '50-52 hrs', 4.6, 'Oct – Mar'),
('route-8', 'Rann of Kutch Circuit', 'https://images.unsplash.com/photo-1664150543913-66f20bf84ba9?auto=format&fit=crop&w=800&q=80', 6150, 'Easy', 'Off-Road', 1180, 100, '20-22 hrs', 4.5, 'Nov – Feb'),
('route-9', 'Coorg Coffee Trails', 'https://images.unsplash.com/photo-1448375240586-882707db888b?auto=format&fit=crop&w=800&q=80', 7320, 'Easy', 'Gravel', 2350, 900, '42-44 hrs', 4.6, 'Oct – Mar'),
('route-10', 'Konkan Highway', 'https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=800&q=80', 9810, 'Intermediate', 'Coastal', 1550, 600, '28-30 hrs', 4.8, 'Nov – Feb'),
('route-11', 'Nandi Hills Climb', 'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=800&q=80', 15200, 'Intermediate', 'Paved', 2300, 400, '40-42 hrs', 4.5, 'Sep – Feb'),
('route-12', 'Sach Pass Adventure', 'https://images.unsplash.com/photo-1519681393784-d120267933ba?auto=format&fit=crop&w=800&q=80', 1420, 'Expert', 'Off-Road', 480, 3100, '13-15 hrs', 4.9, 'Jul – Oct');

Select * from routes;
USE gear_and_ghats;

DROP TABLE IF EXISTS route_waypoints;

CREATE TABLE route_waypoints (
    waypoint_id INT AUTO_INCREMENT PRIMARY KEY,
    route_id VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50),
    description TEXT,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    FOREIGN KEY (route_id) REFERENCES routes(route_id) ON DELETE CASCADE
);

INSERT INTO route_waypoints (route_id, name, type, description, latitude, longitude) VALUES
('route-1', 'Pangong Lake', 'Lake', 'A spectacular high-altitude lake known for its changing shades of blue.', 33.7595, 78.6674),
('route-1', 'Nubra Valley', 'Valley', 'Explore wide valleys, mountain scenery, and the sand dunes near Hunder.', 34.6853, 77.5644),
('route-1', 'Thiksey Monastery', 'Monastery', 'A hilltop monastery with traditional architecture and views of the Indus Valley.', 34.0578, 77.6675),

('route-2', 'Doddabetta Peak', 'Viewpoint', 'A popular high point offering expansive views of the Nilgiri Hills.', 11.4001, 76.7359),
('route-2', 'Ooty Botanical Gardens', 'Garden', 'A landscaped garden with diverse plants and peaceful walking paths.', 11.4167, 76.7114),
('route-2', 'Coonoor', 'Hill town', 'Explore tea gardens, green hills, and quiet viewpoints.', 11.353, 76.7959),

('route-3', 'Sissu', 'Village', 'A mountain village surrounded by waterfalls and Himalayan scenery.', 32.484, 77.1606),
('route-3', 'Jispa', 'Riverside stop', 'A peaceful stop along the Bhaga River, often used by travelers.', 32.6465, 77.1684),
('route-3', 'More Plains', 'High-altitude landscape', 'An expansive high-altitude plateau with sweeping mountain views.', 33.3, 78.0),

('route-4', 'Key Monastery', 'Monastery', 'A famous hilltop monastery overlooking the Spiti River valley.', 32.2985, 78.0081),
('route-4', 'Kibber Village', 'Village', 'A high-altitude village surrounded by rugged mountain scenery.', 32.3634, 78.0106),
('route-4', 'Chandratal Lake', 'Lake', 'A beautiful alpine lake reached by seasonal mountain roads and trails.', 32.4756, 77.6163),

('route-5', 'Tea Museum', 'Museum', 'Discover the region''s tea-growing history and processing traditions.', 10.0892, 77.0597),
('route-5', 'Mattupetty Dam', 'Lake and dam', 'Enjoy reservoir views surrounded by green hills.', 10.105, 77.1268),
('route-5', 'Top Station', 'Viewpoint', 'A popular viewpoint with expansive views across the Western Ghats.', 10.1262, 77.2486),

('route-6', 'Zuluk Viewpoint', 'Viewpoint', 'See the famous series of winding mountain bends.', 27.275, 88.78),
('route-6', 'Thambi Viewpoint', 'Viewpoint', 'A well-known viewpoint overlooking the hairpin bends and surrounding hills.', 27.2758, 88.805),
('route-6', 'Nathang Valley', 'Valley', 'A high-altitude valley with wide-open landscapes and changing seasonal colors.', 27.332, 88.805),

('route-7', 'Aliyar Dam', 'Dam', 'A scenic reservoir near the foothills of the Western Ghats.', 10.478, 76.973),
('route-7', 'Valparai Tea Estates', 'Tea plantation', 'Ride through green tea estates and peaceful mountain scenery.', 10.326, 76.951),
('route-7', 'Loam''s View Point', 'Viewpoint', 'A scenic stop overlooking the surrounding hills and winding roads.', 10.465, 76.973),

('route-8', 'White Rann', 'Salt desert', 'Experience the vast white salt flats, especially beautiful around sunset.', 23.833, 69.8),
('route-8', 'Kalo Dungar', 'Viewpoint', 'A high point offering broad views of the surrounding Rann.', 23.833, 69.53),
('route-8', 'Bhuj', 'Heritage town', 'Explore local crafts, markets, and regional heritage.', 23.241, 69.6669),

('route-9', 'Abbey Falls', 'Waterfall', 'A popular waterfall set amid lush greenery and coffee plantations.', 12.4588, 75.721),
('route-9', 'Raja''s Seat', 'Viewpoint', 'A garden viewpoint known for its sweeping valley views.', 12.421, 75.738),
('route-9', 'Coffee Plantations', 'Plantation', 'Discover Coorg''s coffee-growing landscapes and plantation culture.', 12.38, 75.75),

('route-10', 'Ganpatipule Beach', 'Beach', 'A coastal stop known for its sandy beach and nearby temple.', 17.1448, 73.2666),
('route-10', 'Sindhudurg Fort', 'Historic fort', 'A historic sea fort located off the Malvan coast.', 16.041, 73.463),
('route-10', 'Tarkarli Beach', 'Beach', 'A popular coastal destination with clear waters and sandy shores.', 16.015, 73.513),

('route-11', 'Nandi Hills Viewpoint', 'Viewpoint', 'Enjoy panoramic views from the hilltop on clear mornings.', 13.3702, 77.6835),
('route-11', 'Tipu''s Drop', 'Historic viewpoint', 'A well-known historic cliffside viewpoint within the Nandi Hills area.', 13.3705, 77.682),
('route-11', 'Bhoga Nandeeshwara Temple', 'Temple', 'A historic temple complex at the foothills of Nandi Hills.', 13.4056, 77.6833),

('route-12', 'Chamba', 'Heritage town', 'A historic Himalayan town and a common starting point for regional journeys.', 32.5534, 76.1258),
('route-12', 'Sach Pass', 'Mountain pass', 'A remote high mountain pass known for challenging roads and rugged scenery.', 33.03, 76.37),
('route-12', 'Pangi Valley', 'Valley', 'A remote Himalayan valley with dramatic landscapes and traditional villages.', 32.75, 76.45);

USE gear_and_ghats;

-- 1. Aarav Sharma
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Aarav Sharma', 'aarav.sharma@gearghats.com', 'wnij678', 'RIDERS', TRUE, 4, 850);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'DL-01-2023-4412');

-- 2. Rohan Verma
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Rohan Verma', 'rohan.verma@gearghats.com', 'wnij678', 'RIDERS', TRUE, 3, 620);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'HR-26-2022-8891');

-- 3. Kabir Malhotra
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Kabir Malhotra', 'kabir.malhotra@gearghats.com', 'wnij678', 'RIDERS', TRUE, 6, 1450);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'PB-10-2021-3305');

-- 4. Vikram Singh
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Vikram Singh', 'vikram.singh@gearghats.com', 'wnij678', 'RIDERS', TRUE, 5, 1120);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'RJ-14-2020-7741');

-- 5. Aditya Nair
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Aditya Nair', 'aditya.nair@gearghats.com', 'wnij678', 'RIDERS', TRUE, 2, 340);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'KL-07-2024-5120');

-- 6. Siddharth Joshi
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Siddharth Joshi', 'siddharth.joshi@gearghats.com', 'wnij678', 'RIDERS', TRUE, 7, 1980);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'MH-12-2019-9043');

-- 7. Arjun Mehta
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Arjun Mehta', 'arjun.mehta@gearghats.com', 'wnij678', 'RIDERS', TRUE, 4, 910);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'GJ-01-2022-6618');

-- 8. Devansh Kapoor
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Devansh Kapoor', 'devansh.kapoor@gearghats.com', 'wnij678', 'RIDERS', TRUE, 1, 120);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'CH-01-2025-2190');

-- 9. Pranav Kulkarni
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Pranav Kulkarni', 'pranav.kulkarni@gearghats.com', 'wnij678', 'RIDERS', TRUE, 5, 1280);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'MH-02-2021-5572');

-- 10. Nikhil Reddy
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Nikhil Reddy', 'nikhil.reddy@gearghats.com', 'wnij678', 'RIDERS', TRUE, 3, 540);
INSERT INTO riders (user_id, license_no) VALUES (LAST_INSERT_ID(), 'TS-09-2023-8324');


-- Verify all riders were inserted cleanly
SELECT r.rider_id, u.name, u.email, u.level, u.exp_points, r.license_no
FROM users u
INNER JOIN riders r ON u.user_id = r.user_id;
USE gear_and_ghats;

-- Ensure admins and creators tables exist
CREATE TABLE IF NOT EXISTS admins (
    admin_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS creators (
    creator_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    expertise VARCHAR(100),
    years_experience INT,
    creator_status VARCHAR(20) DEFAULT 'APPLIED',
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 1. Admin: Rajesh Khanna
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Rajesh Khanna', 'rajesh.admin@gearghats.com', 'wnij678', 'ADMINS', TRUE, 10, 5000);
INSERT INTO admins (user_id) VALUES (LAST_INSERT_ID());

-- 2. Admin: Priya Menon
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Priya Menon', 'priya.admin@gearghats.com', 'wnij678', 'ADMINS', TRUE, 10, 4800);
INSERT INTO admins (user_id) VALUES (LAST_INSERT_ID());

-- 3. Creator: Vivek Nair
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Vivek Nair', 'vivek.creator@gearghats.com', 'wnij678', 'CREATORS', TRUE, 8, 2400);
INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Himalayan Off-Roading', 5, 'APPROVED');

-- 4. Creator: Sneha Kulkarni
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Sneha Kulkarni', 'sneha.creator@gearghats.com', 'wnij678', 'CREATORS', TRUE, 7, 1950);
INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Western Ghats Touring', 4, 'APPROVED');

-- 5. Creator: Arjun Gill
INSERT INTO users (name, email, password_hash, role, is_active, level, exp_points)
VALUES ('Arjun Gill', 'arjun.creator@gearghats.com', 'wnij678', 'CREATORS', TRUE, 6, 1600);
INSERT INTO creators (user_id, expertise, years_experience, creator_status)
VALUES (LAST_INSERT_ID(), 'Desert & Coastal Rides', 6, 'APPLIED');

ALTER TABLE users
MODIFY COLUMN role ENUM('RIDERS', 'CREATORS', 'ADMINS', 'RIDER', 'CREATOR', 'ADMIN') NOT NULL;
SET SQL_SAFE_UPDATES = 0;
UPDATE users SET role = 'RIDER'   WHERE role = 'RIDERS';
UPDATE users SET role = 'CREATOR' WHERE role = 'CREATORS';
UPDATE users SET role = 'ADMIN'   WHERE role = 'ADMINS';

ALTER TABLE users
MODIFY COLUMN role ENUM('RIDER', 'CREATOR', 'ADMIN') NOT NULL;

UPDATE users
SET email = REPLACE(email, '@gearghats.com', '@gmail.com')
WHERE email LIKE '%@gearghats.com';

SET SQL_SAFE_UPDATES = 1;

SELECT user_id, name, email, role FROM users ORDER BY user_id;
USE gear_and_ghats;

SELECT user_id, name, email, role, level, exp_points
FROM users
ORDER BY user_id DESC
LIMIT 5;
desc users;
USE gear_and_ghats;

ALTER TABLE users
ADD COLUMN location VARCHAR(100) DEFAULT NULL;
USE gear_and_ghats;

ALTER TABLE users
ADD COLUMN bio VARCHAR(300) DEFAULT NULL,
ADD COLUMN profile_image LONGTEXT DEFAULT NULL,
ADD COLUMN banner_image LONGTEXT DEFAULT NULL;
DESCRIBE users;
select * from users;
select * from route_waypoints;
select * from routes;
CREATE TABLE community_posts (
    post_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    route_id VARCHAR(50) NULL,
    title VARCHAR(200),
    content TEXT NOT NULL,
    image_url LONGTEXT,
    rating TINYINT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id) REFERENCES users(user_id),
    FOREIGN KEY (route_id) REFERENCES routes(route_id)
        ON DELETE SET NULL
);
CREATE TABLE post_likes (
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id, user_id),

    FOREIGN KEY (post_id) REFERENCES community_posts(post_id)
        ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE
);
CREATE TABLE post_comments (
    comment_id INT AUTO_INCREMENT PRIMARY KEY,
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    comment_text TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (post_id) REFERENCES community_posts(post_id)
        ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE
);
CREATE TABLE post_bookmarks (
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id, user_id),

    FOREIGN KEY (post_id) REFERENCES community_posts(post_id)
        ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE
);
SHOW TABLES;
describe post_comments;
DESCRIBE community_posts;
DESCRIBE post_likes;
DESCRIBE post_bookmarks;
DESCRIBE routes;

DESCRIBE community_posts;
SHOW CREATE TABLE community_posts;

SELECT user_id, name, role
FROM users;

SELECT route_id, title
FROM routes;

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

SELECT
    p.post_id,
    u.name AS author_name,
    r.title AS route_title,
    p.title,
    p.content,
    p.rating,
    p.created_at
FROM community_posts p
JOIN users u ON p.user_id = u.user_id
LEFT JOIN routes r ON p.route_id = r.route_id
ORDER BY p.created_at DESC;

select * from users;


SELECT *
FROM community_posts
ORDER BY post_id DESC;

SELECT route_id, title
FROM routes
ORDER BY title;

SELECT
    p.post_id,
    p.user_id,
    p.content,
    p.route_id,
    r.title AS route_title,
    p.rating,
    p.created_at
FROM community_posts p
LEFT JOIN routes r
    ON p.route_id = r.route_id
ORDER BY p.post_id DESC;

SELECT
    p.post_id,
    p.user_id,
    r.title AS route_title,
    p.content,
    p.rating,
    p.created_at
FROM community_posts p
LEFT JOIN routes r
    ON p.route_id = r.route_id
ORDER BY p.post_id DESC;

SHOW COLUMNS FROM community_posts
LIKE 'image_url';

SELECT
    post_id,
    user_id,
    title,
    content,
    route_id,
    rating,
    image_url
FROM community_posts
ORDER BY post_id DESC;

SELECT
    p.post_id,
    p.user_id,
    p.content,
    r.title AS route_title,
    p.rating,
    p.image_url,
    p.created_at
FROM community_posts p
LEFT JOIN routes r
    ON p.route_id = r.route_id
ORDER BY p.post_id DESC;

USE gear_and_ghats;

SHOW CREATE TABLE post_likes;
SHOW INDEX FROM post_likes;

SELECT *
FROM post_likes
ORDER BY created_at DESC;
SELECT * FROM post_likes;
SELECT
    pl.post_id,
    pl.user_id,
    u.name AS liked_by,
    pl.created_at
FROM post_likes pl
JOIN users u
    ON pl.user_id = u.user_id
ORDER BY pl.created_at DESC;

SELECT
    p.post_id,
    p.content,
    COUNT(pl.user_id) AS total_likes
FROM community_posts p
LEFT JOIN post_likes pl
    ON p.post_id = pl.post_id
GROUP BY p.post_id, p.content
ORDER BY p.post_id DESC;

SELECT * FROM post_likes;

DESCRIBE post_comments;
SHOW INDEX FROM post_comments;
SELECT * FROM post_comments;
SHOW CREATE TABLE post_comments;

SELECT
    COLUMN_NAME,
    REFERENCED_TABLE_NAME,
    REFERENCED_COLUMN_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'gear_and_ghats'
AND TABLE_NAME = 'post_comments'
AND REFERENCED_TABLE_NAME IS NOT NULL;

USE gear_and_ghats;

SELECT *
FROM post_comments
ORDER BY comment_id DESC;

SELECT
    c.comment_id,
    c.post_id,
    c.user_id,
    u.name AS author_name,
    c.comment_text,
    c.created_at
FROM post_comments c
JOIN users u
    ON c.user_id = u.user_id
ORDER BY c.comment_id DESC;



SELECT *
FROM post_comments
ORDER BY comment_id DESC;

SELECT
    p.post_id,
    COUNT(c.comment_id) AS total_comments
FROM community_posts p
LEFT JOIN post_comments c
    ON p.post_id = c.post_id
GROUP BY p.post_id
ORDER BY p.post_id DESC;

SELECT
    c.comment_id,
    c.post_id,
    c.user_id,
    u.name AS author_name,
    c.comment_text,
    c.created_at
FROM post_comments c
JOIN users u
    ON c.user_id = u.user_id
ORDER BY c.comment_id DESC;

DESCRIBE post_bookmarks;
SHOW CREATE TABLE post_bookmarks;
SELECT * FROM post_bookmarks;
SELECT
    COLUMN_NAME,
    CONSTRAINT_NAME,
    REFERENCED_TABLE_NAME,
    REFERENCED_COLUMN_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'gear_and_ghats'
AND TABLE_NAME = 'post_bookmarks'
AND REFERENCED_TABLE_NAME IS NOT NULL;

USE gear_and_ghats;

SELECT *
FROM post_bookmarks
ORDER BY created_at DESC;

SELECT
    b.post_id,
    b.user_id,
    u.name AS user_name,
    p.title AS post_title,
    b.created_at
FROM post_bookmarks b
JOIN users u
    ON b.user_id = u.user_id
JOIN community_posts p
    ON b.post_id = p.post_id
ORDER BY b.created_at DESC;

SELECT * FROM post_bookmarks;

SELECT
    post_id,
    user_id,
    created_at
FROM post_bookmarks
ORDER BY post_id, user_id;

USE gear_and_ghats;

SELECT
    b.post_id,
    b.user_id,
    u.name AS user_name,
    b.created_at
FROM post_bookmarks b
JOIN users u
    ON b.user_id = u.user_id
ORDER BY b.post_id, b.user_id;

USE gear_and_ghats;

SELECT
    b.post_id,
    b.user_id AS bookmark_owner_id,
    u.name AS bookmark_owner,
    p.title AS post_title,
    p.user_id AS post_author_id,
    b.created_at AS bookmarked_at
FROM post_bookmarks b
JOIN users u
    ON b.user_id = u.user_id
JOIN community_posts p
    ON b.post_id = p.post_id
ORDER BY
    b.user_id,
    b.created_at DESC,
    b.post_id DESC;
    
    USE gear_and_ghats;

SELECT
    p.post_id,
    p.title,
    u.user_id,
    u.name AS user_name,

    EXISTS (
        SELECT 1
        FROM post_bookmarks pb
        WHERE pb.post_id = p.post_id
        AND pb.user_id = u.user_id
    ) AS is_bookmarked

FROM community_posts p

CROSS JOIN users u

WHERE u.is_active = TRUE

ORDER BY u.user_id, p.post_id;

USE gear_and_ghats;

SELECT
    b.post_id,
    b.user_id,
    u.name AS bookmark_owner,
    p.title AS post_title,
    b.created_at
FROM post_bookmarks b
JOIN users u
    ON b.user_id = u.user_id
JOIN community_posts p
    ON b.post_id = p.post_id
ORDER BY b.created_at DESC;

USE gear_and_ghats;

SELECT
    p.post_id,
    p.route_id,
    u.name AS author_name,
    p.title,
    p.rating,

    (
        SELECT COUNT(*)
        FROM post_likes pl
        WHERE pl.post_id = p.post_id
    ) AS likes_count,

    p.created_at

FROM community_posts p

JOIN users u
    ON p.user_id = u.user_id

WHERE p.route_id = 'YOUR_ROUTE_ID'
  AND p.rating BETWEEN 1 AND 5
  AND u.is_active = TRUE

ORDER BY
    likes_count DESC,
    p.rating DESC,
    p.created_at DESC,
    p.post_id DESC

LIMIT 3;

SELECT
    COUNT(*) AS total_experiences,

    COUNT(
        CASE
            WHEN p.rating BETWEEN 1 AND 5
            THEN 1
        END
    ) AS total_ratings,

    ROUND(
        AVG(
            CASE
                WHEN p.rating BETWEEN 1 AND 5
                THEN p.rating
            END
        ),
        1
    ) AS average_rating

FROM community_posts p

JOIN users u
    ON p.user_id = u.user_id

WHERE p.route_id = 'YOUR_ROUTE_ID'
  AND u.is_active = TRUE;
  CREATE TABLE IF NOT EXISTS route_submissions (
    submission_id      INT AUTO_INCREMENT PRIMARY KEY,
    creator_user_id    INT NOT NULL,
    title              VARCHAR(100) NOT NULL,
    description        TEXT NOT NULL,
    difficulty         ENUM('Easy', 'Intermediate', 'Advanced', 'Expert') NOT NULL,
    terrain            VARCHAR(50) NOT NULL,
    distance_km        DOUBLE NOT NULL,
    elevation_gain_m   DOUBLE NOT NULL,
    est_time           VARCHAR(50) NOT NULL,
    best_season        VARCHAR(50) NULL,
    image_url          VARCHAR(500) NOT NULL,
    approval_status    ENUM('pending', 'approved', 'rejected') NOT NULL DEFAULT 'pending',
    admin_feedback     TEXT NULL,
    reviewed_by        INT NULL,
    reviewed_at        DATETIME NULL,
    published_route_id VARCHAR(50) NULL,
    created_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_submission_published_route (published_route_id),
    INDEX idx_submission_creator (creator_user_id, created_at),
    INDEX idx_submission_status (approval_status, created_at),
    CONSTRAINT fk_submission_creator
        FOREIGN KEY (creator_user_id) REFERENCES users(user_id),
    CONSTRAINT fk_submission_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES users(user_id),
    CONSTRAINT fk_submission_route
        FOREIGN KEY (published_route_id) REFERENCES routes(route_id) ON DELETE SET NULL
);

-- 2. Submission waypoints (sort_order = route order)
CREATE TABLE IF NOT EXISTS route_submission_waypoints (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    submission_id INT NOT NULL,
    sort_order    INT NOT NULL,
    name          VARCHAR(100) NOT NULL,
    latitude      DECIMAL(9,6) NOT NULL,
    longitude     DECIMAL(9,6) NOT NULL,
    description   VARCHAR(500) NULL,
    type          VARCHAR(50) NOT NULL,
    visit_time    VARCHAR(60) NULL,
    INDEX idx_submission_wp (submission_id, sort_order),
    CONSTRAINT fk_submission_wp
        FOREIGN KEY (submission_id) REFERENCES route_submissions(submission_id) ON DELETE CASCADE
);

-- 3. The existing public waypoint table has no itinerary-time column.
--    The Creator form collects one, so published routes need somewhere to keep it.
ALTER TABLE route_waypoints ADD COLUMN visit_time VARCHAR(60) NULL;
