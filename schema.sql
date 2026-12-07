-- Date: 2026-11-16 - Yash
-- Schema for Gym Website Authentication System
CREATE DATABASE IF NOT EXISTS gymdb;
USE gymdb;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    -- Roll Number format: Year + (1000 + auto_increment id), e.g. 20261001, 20261002
    gym_id VARCHAR(20) UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('MEMBER', 'RECEPTIONIST', 'TRAINER', 'OWNER') NOT NULL,
    membership_plan VARCHAR(50) DEFAULT NULL,
    membership_price DECIMAL(10, 2) DEFAULT 0.00,
    membership_start_date DATE DEFAULT NULL,
    membership_end_date DATE DEFAULT NULL,
    membership_duration_days INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Fee Payments & Membership Renewal History
CREATE TABLE IF NOT EXISTS fee_payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    gym_id VARCHAR(20),
    member_email VARCHAR(100) NOT NULL,
    member_name VARCHAR(100) NOT NULL,
    plan_type VARCHAR(50) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    payment_mode VARCHAR(50) NOT NULL,
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    renewal_due_date DATE NOT NULL
);

-- Member Attendance & Check-In Log
CREATE TABLE IF NOT EXISTS attendance (
    id INT AUTO_INCREMENT PRIMARY KEY,
    gym_id VARCHAR(20) NOT NULL,
    member_name VARCHAR(100) NOT NULL,
    member_email VARCHAR(100) NOT NULL,
    check_in_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Member Booked Fitness Classes & Sessions
CREATE TABLE IF NOT EXISTS booked_sessions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    gym_id VARCHAR(20),
    member_email VARCHAR(100) NOT NULL,
    member_name VARCHAR(100) NOT NULL,
    class_name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    level VARCHAR(50),
    duration VARCHAR(50) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    schedule_slot VARCHAR(100),
    status VARCHAR(50) DEFAULT 'CONFIRMED',
    booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =========================================================================
-- Dynamis Personalized Diet Planner Schema
-- =========================================================================

-- Member Diet Profile & MCQ Preferences (Linked 1:1 with users.id)
CREATE TABLE IF NOT EXISTS member_diet_preferences (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    gym_id VARCHAR(20),
    member_email VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    sex VARCHAR(20) NOT NULL,
    height_cm DECIMAL(5, 2) NOT NULL,
    weight_kg DECIMAL(5, 2) NOT NULL,
    body_type VARCHAR(30) NOT NULL,
    fitness_goal VARCHAR(60) NOT NULL,
    activity_level VARCHAR(40) NOT NULL,
    dietary_preference VARCHAR(30) NOT NULL,
    preferred_cuisine VARCHAR(60) NOT NULL,
    preferred_category VARCHAR(60) DEFAULT 'All Categories',
    disliked_foods VARCHAR(255),
    allergies VARCHAR(255),
    meals_per_day INT NOT NULL DEFAULT 5,
    daily_budget DECIMAL(8, 2) NOT NULL,
    macro_preference VARCHAR(40) NOT NULL,
    bmr DECIMAL(8, 2),
    maintenance_calories INT,
    target_calories INT,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Food Items Catalog
CREATE TABLE IF NOT EXISTS food_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    food_name VARCHAR(120) NOT NULL UNIQUE,
    food_category VARCHAR(50) NOT NULL,
    dietary_classification VARCHAR(30) NOT NULL,
    cuisine VARCHAR(50) NOT NULL,
    meal_slot VARCHAR(80) NOT NULL,
    serving_size VARCHAR(60) NOT NULL,
    calories INT NOT NULL,
    protein DECIMAL(6, 2) NOT NULL,
    carbohydrates DECIMAL(6, 2) NOT NULL,
    fats DECIMAL(6, 2) NOT NULL,
    price_per_serving DECIMAL(7, 2) NOT NULL,
    allergen_tags VARCHAR(120) DEFAULT 'none'
);

-- Generated & Saved Personalized Diet Plans (Linked to users.id)
CREATE TABLE IF NOT EXISTS personalized_diet_plans (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    gym_id VARCHAR(20),
    member_email VARCHAR(100) NOT NULL,
    plan_title VARCHAR(120) NOT NULL,
    fitness_goal VARCHAR(60) NOT NULL,
    body_type VARCHAR(30) NOT NULL,
    target_calories INT NOT NULL,
    total_calories INT NOT NULL,
    total_protein DECIMAL(7, 2) NOT NULL,
    total_carbs DECIMAL(7, 2) NOT NULL,
    total_fats DECIMAL(7, 2) NOT NULL,
    total_cost DECIMAL(8, 2) NOT NULL,
    status VARCHAR(30) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Individual Meals within a Personalized Diet Plan
CREATE TABLE IF NOT EXISTS diet_plan_meals (
    id INT AUTO_INCREMENT PRIMARY KEY,
    plan_id INT NOT NULL,
    meal_slot VARCHAR(40) NOT NULL,
    food_id INT NOT NULL,
    food_name VARCHAR(120) NOT NULL,
    serving_size VARCHAR(60) NOT NULL,
    servings_multiplier DECIMAL(4, 2) DEFAULT 1.00,
    calories INT NOT NULL,
    protein DECIMAL(6, 2) NOT NULL,
    carbs DECIMAL(6, 2) NOT NULL,
    fats DECIMAL(6, 2) NOT NULL,
    cost DECIMAL(7, 2) NOT NULL,
    match_score INT DEFAULT 0,
    FOREIGN KEY (plan_id) REFERENCES personalized_diet_plans(id) ON DELETE CASCADE,
    FOREIGN KEY (food_id) REFERENCES food_items(id)
);

-- Meal Replacement Audit Log
CREATE TABLE IF NOT EXISTS meal_replacements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    plan_id INT NOT NULL,
    user_id INT NOT NULL,
    meal_slot VARCHAR(40) NOT NULL,
    old_food_id INT NOT NULL,
    old_food_name VARCHAR(120) NOT NULL,
    new_food_id INT NOT NULL,
    new_food_name VARCHAR(120) NOT NULL,
    replaced_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (plan_id) REFERENCES personalized_diet_plans(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Optional: Initial Seed Users for testing each role if needed (passwords: 'admin123' hashed)
-- You can register them via the UI or run SQL seeds.
