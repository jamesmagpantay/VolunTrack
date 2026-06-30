-- ============================================================
-- Event Volunteer Management System - Database Schema (DDL)
-- Mirrors the normalized (3NF) model in "EVMS Tables Updated.xlsx".
-- Run this first, then seed.sql.
--   mysql -u root -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS event_volunteer_db;
USE event_volunteer_db;

-- Drop everything so the script is safely re-runnable. FK checks are disabled
-- so drop order (and any legacy tables like training_orientation) don't matter.
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS volunteer_assignment;
DROP TABLE IF EXISTS meeting_details;
DROP TABLE IF EXISTS role_lead;
DROP TABLE IF EXISTS shift;
DROP TABLE IF EXISTS location;
DROP TABLE IF EXISTS role;
DROP TABLE IF EXISTS volunteer;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS training_orientation; -- legacy table from the previous model
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Users Table (For Authentication)
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'Admin'
);

-- 2. Volunteer Table (3NF - Volunteer)
CREATE TABLE volunteer (
    volunteer_id VARCHAR(20) PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Active',
    category VARCHAR(20) NOT NULL DEFAULT 'Repeater'
);

-- 3. Role Table (3NF - Role)
CREATE TABLE role (
    role_id VARCHAR(20) PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL,
    role_description TEXT
);

-- 4. Role Lead Table (3NF - Role_Lead): the lead/supervisor for each role
CREATE TABLE role_lead (
    lead_id VARCHAR(20) PRIMARY KEY,
    role_id VARCHAR(20),
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(20),
    FOREIGN KEY (role_id) REFERENCES role(role_id) ON DELETE SET NULL
);

-- 5. Location Table (3NF - Location)
CREATE TABLE location (
    location_id VARCHAR(20) PRIMARY KEY,
    venue_name VARCHAR(100) NOT NULL,
    max_capacity INT NOT NULL
);

-- 6. Shift Table (3NF - Shift)
CREATE TABLE shift (
    shift_id VARCHAR(20) PRIMARY KEY,
    event_date VARCHAR(30) NOT NULL,
    shift_start_time VARCHAR(20) NOT NULL,
    shift_end_time VARCHAR(20) NOT NULL
);

-- 7. Meeting Details Table (3NF - Meeting_Details): orientation / briefing dates
CREATE TABLE meeting_details (
    meeting_id VARCHAR(20) PRIMARY KEY,
    meeting_date VARCHAR(30) NOT NULL,
    location_id VARCHAR(20),
    FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE SET NULL
);

-- 8. Volunteer Assignment Table (3NF - Volunteer_Assignment)
CREATE TABLE volunteer_assignment (
    assignment_id VARCHAR(20) PRIMARY KEY,
    volunteer_id VARCHAR(20),
    shift_id VARCHAR(20),
    role_id VARCHAR(20),
    lead_id VARCHAR(20),
    location_id VARCHAR(20),
    FOREIGN KEY (volunteer_id) REFERENCES volunteer(volunteer_id) ON DELETE CASCADE,
    FOREIGN KEY (shift_id) REFERENCES shift(shift_id) ON DELETE SET NULL,
    FOREIGN KEY (role_id) REFERENCES role(role_id) ON DELETE SET NULL,
    FOREIGN KEY (lead_id) REFERENCES role_lead(lead_id) ON DELETE SET NULL,
    FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE SET NULL
);
