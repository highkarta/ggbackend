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