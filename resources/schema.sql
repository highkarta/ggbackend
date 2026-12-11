
-- ============================================================
-- GEAR & GHATS
-- Database Schema
-- Database Engine: MySQL
-- ============================================================
-- Purpose: Initialize the database structure.
-- Seed data: seed.sql
-- Optional development data: demo_data.sql
--
-- This file is intended for fresh database installations.
-- It does not migrate existing table definitions.
-- ============================================================

CREATE DATABASE IF NOT EXISTS gear_and_ghats;

USE gear_and_ghats;


-- ============================================================
-- SECTION 1: USERS AND ROLES
-- ============================================================

-- 1. Users

CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('RIDER', 'CREATOR', 'ADMIN') NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    level INT DEFAULT 1,
    exp_points INT DEFAULT 0,
    location VARCHAR(100) DEFAULT NULL,
    bio VARCHAR(300) DEFAULT NULL,
    profile_image LONGTEXT DEFAULT NULL,
    banner_image LONGTEXT DEFAULT NULL
);


-- 2. Riders

CREATE TABLE IF NOT EXISTS riders (
    rider_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    license_no VARCHAR(50) UNIQUE,

    FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
);


-- 3. Admins

CREATE TABLE IF NOT EXISTS admins (
    admin_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,

    FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
);


-- 4. Creators

CREATE TABLE IF NOT EXISTS creators (
    creator_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    expertise VARCHAR(100),
    years_experience INT,
    creator_status VARCHAR(20) DEFAULT 'APPLIED',

    FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
);


-- ============================================================
-- SECTION 2: MOTORCYCLES
-- ============================================================

-- 5. Bikes

CREATE TABLE IF NOT EXISTS bikes (
    bike_id INT AUTO_INCREMENT PRIMARY KEY,
    brand VARCHAR(50) NOT NULL,
    model VARCHAR(50) NOT NULL,
    displacement INT,
    custom_details TEXT
);


-- ============================================================
-- SECTION 3: ROUTES AND WAYPOINTS
-- ============================================================

-- 6. Published Routes

-- 6. Published Routes

CREATE TABLE IF NOT EXISTS routes (
    route_id VARCHAR(50) PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    description TEXT NULL,
    image_url VARCHAR(500),
    riders_count INT DEFAULT 0,

    difficulty ENUM(
        'Easy',
        'Intermediate',
        'Advanced',
        'Expert'
    ) NOT NULL,

    terrain VARCHAR(50),
    distance_km DOUBLE,
    elevation_gain_m DOUBLE,
    est_time VARCHAR(50),
    rating DOUBLE,
    best_season VARCHAR(50),

    published_by_admin INT NULL,

    CONSTRAINT fk_route_publishing_admin
        FOREIGN KEY (published_by_admin)
        REFERENCES users(user_id)
        ON DELETE SET NULL
);


-- 7. Published Route Waypoints

CREATE TABLE IF NOT EXISTS route_waypoints (
    waypoint_id INT AUTO_INCREMENT PRIMARY KEY,
    route_id VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50),
    description TEXT,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    visit_time VARCHAR(60) NULL,

    FOREIGN KEY (route_id)
        REFERENCES routes(route_id)
        ON DELETE CASCADE
);

-- ============================================================
-- SECTION 4: COMMUNITY
-- ============================================================

-- 8. Community Posts and Route Reviews

CREATE TABLE IF NOT EXISTS community_posts (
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

    FOREIGN KEY (user_id)
        REFERENCES users(user_id),

    FOREIGN KEY (route_id)
        REFERENCES routes(route_id)
        ON DELETE SET NULL
);


-- 9. Post Likes

CREATE TABLE IF NOT EXISTS post_likes (
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id, user_id),

    FOREIGN KEY (post_id)
        REFERENCES community_posts(post_id)
        ON DELETE CASCADE,

    FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
);


-- 10. Post Comments

CREATE TABLE IF NOT EXISTS post_comments (
    comment_id INT AUTO_INCREMENT PRIMARY KEY,
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    comment_text TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (post_id)
        REFERENCES community_posts(post_id)
        ON DELETE CASCADE,

    FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
);


-- 11. Post Bookmarks

CREATE TABLE IF NOT EXISTS post_bookmarks (
    post_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (post_id, user_id),

    FOREIGN KEY (post_id)
        REFERENCES community_posts(post_id)
        ON DELETE CASCADE,

    FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
);


-- ============================================================
-- SECTION 5: CREATOR AND ADMIN WORKFLOW
-- ============================================================

-- 12. Route Submissions

CREATE TABLE IF NOT EXISTS route_submissions (
    submission_id INT AUTO_INCREMENT PRIMARY KEY,
    creator_user_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    difficulty ENUM(
        'Easy',
        'Intermediate',
        'Advanced',
        'Expert'
    ) NOT NULL,
    terrain VARCHAR(50) NOT NULL,
    distance_km DOUBLE NOT NULL,
    elevation_gain_m DOUBLE NOT NULL,
    est_time VARCHAR(50) NOT NULL,
    best_season VARCHAR(50) NULL,
    image_url VARCHAR(500) NOT NULL,

    approval_status ENUM(
        'pending',
        'approved',
        'rejected'
    ) NOT NULL DEFAULT 'pending',

    admin_feedback TEXT NULL,
    reviewed_by INT NULL,
    reviewed_at DATETIME NULL,
    published_route_id VARCHAR(50) NULL,

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uq_submission_published_route (
        published_route_id
    ),

    INDEX idx_submission_creator (
        creator_user_id,
        created_at
    ),

    INDEX idx_submission_status (
        approval_status,
        created_at
    ),

    CONSTRAINT fk_submission_creator
        FOREIGN KEY (creator_user_id)
        REFERENCES users(user_id),

    CONSTRAINT fk_submission_reviewer
        FOREIGN KEY (reviewed_by)
        REFERENCES users(user_id),

    CONSTRAINT fk_submission_route
        FOREIGN KEY (published_route_id)
        REFERENCES routes(route_id)
        ON DELETE SET NULL
);


-- 13. Route Submission Waypoints

CREATE TABLE IF NOT EXISTS route_submission_waypoints (
    id INT AUTO_INCREMENT PRIMARY KEY,
    submission_id INT NOT NULL,
    sort_order INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    latitude DECIMAL(9,6) NOT NULL,
    longitude DECIMAL(9,6) NOT NULL,
    description VARCHAR(500) NULL,
    type VARCHAR(50) NOT NULL,
    visit_time VARCHAR(60) NULL,

    INDEX idx_submission_wp (
        submission_id,
        sort_order
    ),

    CONSTRAINT fk_submission_wp
        FOREIGN KEY (submission_id)
        REFERENCES route_submissions(submission_id)
        ON DELETE CASCADE
);

-- ============================================================
-- END OF DATABASE SCHEMA
-- ============================================================
