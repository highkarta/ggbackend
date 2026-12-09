-- ==========================================================
-- Gear & Ghats - Creator route submissions migration
-- Non-destructive: only creates 2 new tables and adds ONE
-- nullable column to route_waypoints. No data is deleted.
--
-- Run in MySQL Workbench: open this file, make sure the
-- gear_and_ghats schema is selected, then click Execute (lightning bolt).
-- Run it only ONCE (the ALTER at the bottom fails if repeated).
-- ==========================================================

USE gear_and_ghats;

-- 1. Submissions (pending / rejected stay here, never in `routes`)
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
