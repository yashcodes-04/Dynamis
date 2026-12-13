/**
 * Date: 2026-11-16 - Yash
 */
package com.gym.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class DBConnection {

    private static String url;
    private static String user;
    private static String password;
    private static boolean initialized = false;

    static {
        loadConfig();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("Warning: MySQL JDBC Driver not found in classpath: " + e.getMessage());
        }
    }

    private static synchronized void loadConfig() {
        Properties props = new Properties();
        boolean loaded = false;

        // 1. Try loading directly from file system (working directory)
        File propFile = new File("db.properties");
        if (propFile.exists()) {
            try (InputStream input = new FileInputStream(propFile)) {
                props.load(input);
                loaded = true;
            } catch (Exception e) {
                System.err.println("Error reading db.properties: " + e.getMessage());
            }
        }

        // 2. Fallback: Try loading from classpath
        if (!loaded) {
            try (InputStream cpInput = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (cpInput != null) {
                    props.load(cpInput);
                    loaded = true;
                }
            } catch (Exception e) {
                System.err.println("Error reading db.properties from classpath: " + e.getMessage());
            }
        }

        if (loaded) {
            url = props.getProperty("db.url");
            user = props.getProperty("db.user");
            password = props.getProperty("db.password");
            if (url != null) url = url.trim();
            if (user != null) user = user.trim();
            if (password != null) password = password.trim();
        } else {
            System.err.println("ERROR: Could not locate db.properties in workspace or classpath.");
        }
    }

    public static Connection getConnection() throws SQLException {
        if (url == null || user == null) {
            loadConfig();
            if (url == null || user == null) {
                throw new SQLException("Unable to establish connection: db.properties could not be loaded.");
            }
        }

        Connection conn = null;
        try {
            conn = DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            // MySQL error code 1049 is "Unknown database"
            if (e.getErrorCode() == 1049 || (e.getMessage() != null && e.getMessage().toLowerCase().contains("unknown database"))) {
                createDatabaseIfNotExists();
                conn = DriverManager.getConnection(url, user, password);
            } else {
                throw e;
            }
        }

        if (!initialized) {
            initTable(conn);
            initialized = true;
        }
        return conn;
    }

    private static void createDatabaseIfNotExists() {
        try {
            String serverUrl = url;
            String dbName = "gymdb";

            int protoEnd = url.indexOf("://");
            int slashIndex = (protoEnd != -1) ? url.indexOf("/", protoEnd + 3) : url.indexOf("/");

            if (slashIndex != -1) {
                int questionIndex = url.indexOf("?", slashIndex);
                if (questionIndex != -1) {
                    dbName = url.substring(slashIndex + 1, questionIndex);
                    serverUrl = url.substring(0, slashIndex + 1) + url.substring(questionIndex);
                } else {
                    dbName = url.substring(slashIndex + 1);
                    serverUrl = url.substring(0, slashIndex + 1);
                }
            }

            try (Connection serverConn = DriverManager.getConnection(serverUrl, user, password);
                 Statement stmt = serverConn.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName + "`");
                System.out.println("Auto-created missing database: " + dbName);
            }
        } catch (Exception ex) {
            System.err.println("Could not auto-create database: " + ex.getMessage());
        }
    }

    private static void initTable(Connection conn) {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS users ("
                + "id INT AUTO_INCREMENT PRIMARY KEY,"
                + "gym_id VARCHAR(20) UNIQUE,"
                + "full_name VARCHAR(100) NOT NULL,"
                + "email VARCHAR(100) NOT NULL UNIQUE,"
                + "phone VARCHAR(20),"
                + "password_hash VARCHAR(255) NOT NULL,"
                + "role ENUM('MEMBER', 'RECEPTIONIST', 'TRAINER', 'OWNER') NOT NULL,"
                + "assigned_trainer VARCHAR(100) DEFAULT NULL,"
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                + ");";

        String createFeePaymentsSQL = "CREATE TABLE IF NOT EXISTS fee_payments ("
                + "id INT AUTO_INCREMENT PRIMARY KEY,"
                + "gym_id VARCHAR(20),"
                + "member_email VARCHAR(100) NOT NULL,"
                + "member_name VARCHAR(100) NOT NULL,"
                + "plan_type VARCHAR(50) NOT NULL,"
                + "amount DECIMAL(10, 2) NOT NULL,"
                + "payment_mode VARCHAR(50) NOT NULL,"
                + "payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                + "renewal_due_date DATE NOT NULL"
                + ");";

        String createAttendanceSQL = "CREATE TABLE IF NOT EXISTS attendance ("
                + "id INT AUTO_INCREMENT PRIMARY KEY,"
                + "gym_id VARCHAR(20) NOT NULL,"
                + "member_name VARCHAR(100) NOT NULL,"
                + "member_email VARCHAR(100) NOT NULL,"
                + "check_in_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                + ");";

        String createBookedSessionsSQL = "CREATE TABLE IF NOT EXISTS booked_sessions ("
                + "id INT AUTO_INCREMENT PRIMARY KEY,"
                + "gym_id VARCHAR(20),"
                + "member_email VARCHAR(100) NOT NULL,"
                + "member_name VARCHAR(100) NOT NULL,"
                + "class_name VARCHAR(100) NOT NULL,"
                + "description VARCHAR(255),"
                + "level VARCHAR(50),"
                + "duration VARCHAR(50) NOT NULL,"
                + "price DECIMAL(10, 2) NOT NULL,"
                + "schedule_slot VARCHAR(100),"
                + "status VARCHAR(50) DEFAULT 'CONFIRMED',"
                + "booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                + ");";

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSQL);

            // Add gym_id to users if not present and backfill existing users
            try {
                java.sql.DatabaseMetaData meta = conn.getMetaData();
                try (ResultSet rs = meta.getColumns(null, null, "users", "gym_id")) {
                    if (!rs.next()) {
                        stmt.execute("ALTER TABLE users ADD COLUMN gym_id VARCHAR(20) UNIQUE AFTER id");
                    }
                }
                stmt.execute("UPDATE users SET gym_id = CONCAT(YEAR(COALESCE(created_at, NOW())), 1000 + id) WHERE gym_id IS NULL OR gym_id = '' OR gym_id LIKE 'GYM-%'");
            } catch (Exception ex) {
                System.err.println("Note on users gym_id migration: " + ex.getMessage());
            }

            // Add membership columns to users if not present
            try {
                java.sql.DatabaseMetaData meta = conn.getMetaData();
                try (ResultSet rs = meta.getColumns(null, null, "users", "membership_plan")) {
                    if (!rs.next()) {
                        stmt.execute("ALTER TABLE users ADD COLUMN membership_plan VARCHAR(50) DEFAULT NULL");
                        stmt.execute("ALTER TABLE users ADD COLUMN membership_price DECIMAL(10, 2) DEFAULT 0.00");
                        stmt.execute("ALTER TABLE users ADD COLUMN membership_start_date DATE DEFAULT NULL");
                        stmt.execute("ALTER TABLE users ADD COLUMN membership_end_date DATE DEFAULT NULL");
                        stmt.execute("ALTER TABLE users ADD COLUMN membership_duration_days INT DEFAULT 0");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Note on users membership columns migration: " + ex.getMessage());
            }

            // Add assigned_trainer column to users if not present
            try {
                java.sql.DatabaseMetaData meta = conn.getMetaData();
                try (ResultSet rs = meta.getColumns(null, null, "users", "assigned_trainer")) {
                    if (!rs.next()) {
                        stmt.execute("ALTER TABLE users ADD COLUMN assigned_trainer VARCHAR(100) DEFAULT NULL");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Note on users assigned_trainer migration: " + ex.getMessage());
            }

            stmt.execute(createFeePaymentsSQL);

            // Add gym_id to fee_payments if not present
            try {
                java.sql.DatabaseMetaData meta = conn.getMetaData();
                try (ResultSet rs = meta.getColumns(null, null, "fee_payments", "gym_id")) {
                    if (!rs.next()) {
                        stmt.execute("ALTER TABLE fee_payments ADD COLUMN gym_id VARCHAR(20) AFTER id");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Note on fee_payments gym_id migration: " + ex.getMessage());
            }

            stmt.execute(createAttendanceSQL);
            stmt.execute(createBookedSessionsSQL);

            String createTraineesSQL = "CREATE TABLE IF NOT EXISTS trainees ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "gym_id VARCHAR(20) UNIQUE,"
                    + "full_name VARCHAR(100) NOT NULL,"
                    + "email VARCHAR(100) NOT NULL UNIQUE,"
                    + "phone VARCHAR(20),"
                    + "body_type VARCHAR(50) DEFAULT 'Mesomorph',"
                    + "fitness_goal VARCHAR(100) DEFAULT 'General Fitness',"
                    + "current_weight DECIMAL(5, 2) DEFAULT 70.00,"
                    + "target_weight DECIMAL(5, 2) DEFAULT 75.00,"
                    + "height_cm DECIMAL(5, 2) DEFAULT 175.00,"
                    + "assigned_diet_plan VARCHAR(100) DEFAULT 'Standard Maintenance',"
                    + "trainer_notes TEXT,"
                    + "assigned_trainer VARCHAR(100) DEFAULT 'Lead Trainer',"
                    + "status VARCHAR(50) DEFAULT 'Active',"
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
                    + ");";

            String createDietPlansSQL = "CREATE TABLE IF NOT EXISTS diet_plans ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "plan_name VARCHAR(100) NOT NULL UNIQUE,"
                    + "body_type VARCHAR(50) NOT NULL,"
                    + "goal VARCHAR(100) NOT NULL,"
                    + "daily_calories INT NOT NULL,"
                    + "protein_grams INT NOT NULL,"
                    + "carbs_grams INT NOT NULL,"
                    + "fats_grams INT NOT NULL,"
                    + "water_liters DECIMAL(3, 1) NOT NULL,"
                    + "breakfast TEXT,"
                    + "mid_morning_snack TEXT,"
                    + "lunch TEXT,"
                    + "pre_workout TEXT,"
                    + "post_workout TEXT,"
                    + "dinner TEXT,"
                    + "guidelines TEXT"
                    + ");";

            stmt.execute(createTraineesSQL);
            stmt.execute(createDietPlansSQL);

            // Personalized Diet Planner Tables
            String createMemberPrefsSQL = "CREATE TABLE IF NOT EXISTS member_diet_preferences ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "user_id INT NOT NULL UNIQUE,"
                    + "gym_id VARCHAR(20),"
                    + "member_email VARCHAR(100) NOT NULL,"
                    + "age INT NOT NULL,"
                    + "sex VARCHAR(20) NOT NULL,"
                    + "height_cm DECIMAL(5, 2) NOT NULL,"
                    + "weight_kg DECIMAL(5, 2) NOT NULL,"
                    + "body_type VARCHAR(30) NOT NULL,"
                    + "fitness_goal VARCHAR(60) NOT NULL,"
                    + "activity_level VARCHAR(40) NOT NULL,"
                    + "dietary_preference VARCHAR(30) NOT NULL,"
                    + "preferred_category VARCHAR(60) DEFAULT 'All Categories',"
                    + "disliked_foods VARCHAR(255),"
                    + "allergies VARCHAR(255),"
                    + "meals_per_day INT NOT NULL DEFAULT 5,"
                    + "daily_budget DECIMAL(8, 2) NOT NULL,"
                    + "macro_preference VARCHAR(40) NOT NULL,"
                    + "bmr DECIMAL(8, 2),"
                    + "maintenance_calories INT,"
                    + "target_calories INT,"
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");";

            String createFoodItemsSQL = "CREATE TABLE IF NOT EXISTS food_items ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "food_name VARCHAR(120) NOT NULL UNIQUE,"
                    + "food_category VARCHAR(50) NOT NULL,"
                    + "dietary_classification VARCHAR(30) NOT NULL,"
                    + "meal_slot VARCHAR(80) NOT NULL,"
                    + "serving_size VARCHAR(60) NOT NULL,"
                    + "calories INT NOT NULL,"
                    + "protein DECIMAL(6, 2) NOT NULL,"
                    + "carbohydrates DECIMAL(6, 2) NOT NULL,"
                    + "fats DECIMAL(6, 2) NOT NULL,"
                    + "price_per_serving DECIMAL(7, 2) NOT NULL,"
                    + "allergen_tags VARCHAR(120) DEFAULT 'none'"
                    + ");";

            String createPersonalizedPlansSQL = "CREATE TABLE IF NOT EXISTS personalized_diet_plans ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "user_id INT NOT NULL,"
                    + "gym_id VARCHAR(20),"
                    + "member_email VARCHAR(100) NOT NULL,"
                    + "plan_title VARCHAR(120) NOT NULL,"
                    + "fitness_goal VARCHAR(60) NOT NULL,"
                    + "body_type VARCHAR(30) NOT NULL,"
                    + "target_calories INT NOT NULL,"
                    + "total_calories INT NOT NULL,"
                    + "total_protein DECIMAL(7, 2) NOT NULL,"
                    + "total_carbs DECIMAL(7, 2) NOT NULL,"
                    + "total_fats DECIMAL(7, 2) NOT NULL,"
                    + "total_cost DECIMAL(8, 2) NOT NULL,"
                    + "status VARCHAR(30) DEFAULT 'ACTIVE',"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");";

            String createDietPlanMealsSQL = "CREATE TABLE IF NOT EXISTS diet_plan_meals ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "plan_id INT NOT NULL,"
                    + "meal_slot VARCHAR(40) NOT NULL,"
                    + "food_id INT NOT NULL,"
                    + "food_name VARCHAR(120) NOT NULL,"
                    + "serving_size VARCHAR(60) NOT NULL,"
                    + "servings_multiplier DECIMAL(4, 2) DEFAULT 1.00,"
                    + "calories INT NOT NULL,"
                    + "protein DECIMAL(6, 2) NOT NULL,"
                    + "carbs DECIMAL(6, 2) NOT NULL,"
                    + "fats DECIMAL(6, 2) NOT NULL,"
                    + "cost DECIMAL(7, 2) NOT NULL,"
                    + "match_score INT DEFAULT 0,"
                    + "FOREIGN KEY (plan_id) REFERENCES personalized_diet_plans(id) ON DELETE CASCADE,"
                    + "FOREIGN KEY (food_id) REFERENCES food_items(id)"
                    + ");";

            String createMealReplacementsSQL = "CREATE TABLE IF NOT EXISTS meal_replacements ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "plan_id INT NOT NULL,"
                    + "user_id INT NOT NULL,"
                    + "meal_slot VARCHAR(40) NOT NULL,"
                    + "old_food_id INT NOT NULL,"
                    + "old_food_name VARCHAR(120) NOT NULL,"
                    + "new_food_id INT NOT NULL,"
                    + "new_food_name VARCHAR(120) NOT NULL,"
                    + "replaced_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY (plan_id) REFERENCES personalized_diet_plans(id) ON DELETE CASCADE,"
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");";

            stmt.execute(createMemberPrefsSQL);
            stmt.execute(createFoodItemsSQL);
            stmt.execute(createPersonalizedPlansSQL);
            stmt.execute(createDietPlanMealsSQL);
            stmt.execute(createMealReplacementsSQL);

            // Migrate member_diet_preferences and food_items columns cleanly
            try {
                java.sql.DatabaseMetaData meta = conn.getMetaData();
                try (ResultSet rs = meta.getColumns(null, null, "member_diet_preferences", "preferred_category")) {
                    if (!rs.next()) {
                        stmt.execute("ALTER TABLE member_diet_preferences ADD COLUMN preferred_category VARCHAR(60) DEFAULT 'All Categories' AFTER dietary_preference");
                    }
                }
                try (ResultSet rs = meta.getColumns(null, null, "member_diet_preferences", "preferred_cuisine")) {
                    if (rs.next()) {
                        stmt.execute("ALTER TABLE member_diet_preferences DROP COLUMN preferred_cuisine");
                    }
                }
                try (ResultSet rs = meta.getColumns(null, null, "food_items", "cuisine")) {
                    if (rs.next()) {
                        stmt.execute("ALTER TABLE food_items DROP COLUMN cuisine");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Note on personalized diet table migration: " + ex.getMessage());
            }

            // Seed/sync default food items using ON DUPLICATE KEY UPDATE so categories stay aligned
            try {
                String foodSeedSql = "INSERT INTO food_items (food_name, food_category, dietary_classification, "
                        + "meal_slot, serving_size, calories, protein, carbohydrates, fats, price_per_serving, allergen_tags) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE food_category = VALUES(food_category), "
                        + "dietary_classification = VALUES(dietary_classification), "
                        + "meal_slot = VALUES(meal_slot), serving_size = VALUES(serving_size), "
                        + "calories = VALUES(calories), protein = VALUES(protein), carbohydrates = VALUES(carbohydrates), "
                        + "fats = VALUES(fats), price_per_serving = VALUES(price_per_serving), allergen_tags = VALUES(allergen_tags)";
                try (java.sql.PreparedStatement fps = conn.prepareStatement(foodSeedSql)) {
                    for (com.gym.model.FoodItem fi : com.gym.model.FoodItem.getDefaultFoodSeed()) {
                        fps.setString(1, fi.getFoodName());
                        fps.setString(2, fi.getFoodCategory());
                        fps.setString(3, fi.getDietaryClassification());
                        fps.setString(4, fi.getMealSlot());
                        fps.setString(5, fi.getServingSize());
                        fps.setInt(6, fi.getCalories());
                        fps.setDouble(7, fi.getProtein());
                        fps.setDouble(8, fi.getCarbohydrates());
                        fps.setDouble(9, fi.getFats());
                        fps.setDouble(10, fi.getPricePerServing());
                        fps.setString(11, fi.getAllergenTags());
                        fps.addBatch();
                    }
                    fps.executeBatch();
                }
            } catch (Exception ex) {
                System.err.println("Note on food_items seeding: " + ex.getMessage());
            }

            // Seed default curated diet plans into database if empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM diet_plans")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    String seedSql = "INSERT INTO diet_plans (plan_name, body_type, goal, daily_calories, protein_grams, carbs_grams, "
                            + "fats_grams, water_liters, breakfast, mid_morning_snack, lunch, pre_workout, post_workout, dinner, guidelines) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (java.sql.PreparedStatement ps = conn.prepareStatement(seedSql)) {
                        for (com.gym.model.DietPlan dp : com.gym.model.DietPlan.getDefaultDietPlans()) {
                            ps.setString(1, dp.getPlanName());
                            ps.setString(2, dp.getBodyType());
                            ps.setString(3, dp.getGoal());
                            ps.setInt(4, dp.getDailyCalories());
                            ps.setInt(5, dp.getProteinGrams());
                            ps.setInt(6, dp.getCarbsGrams());
                            ps.setInt(7, dp.getFatsGrams());
                            ps.setDouble(8, dp.getWaterLiters());
                            ps.setString(9, dp.getBreakfast() != null ? dp.getBreakfast() : "");
                            ps.setString(10, dp.getMidMorningSnack() != null ? dp.getMidMorningSnack() : "");
                            ps.setString(11, dp.getLunch() != null ? dp.getLunch() : "");
                            ps.setString(12, dp.getPreWorkout() != null ? dp.getPreWorkout() : "");
                            ps.setString(13, dp.getPostWorkout() != null ? dp.getPostWorkout() : "");
                            ps.setString(14, dp.getDinner() != null ? dp.getDinner() : "");
                            ps.setString(15, dp.getGuidelines() != null ? dp.getGuidelines() : "");
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
            } catch (Exception ex) {
                System.err.println("Note on diet_plans seeding: " + ex.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("Note on table check: " + e.getMessage());
        }
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (Exception e) {
            return false;
        }
    }
}
