/**
 * Date: 2026-12-07
 * Syllabus: Lecture 13-14 (Synchronized), Lecture 17-20 (JDBC Transactions, PreparedStatement CRUD),
 *           Lecture 24 (GenericDAO<PersonalizedDietPlan, Integer>)
 */
package com.gym.dao;

import com.gym.config.DBConnection;
import com.gym.exception.GymException;
import com.gym.exception.ValidationException;
import com.gym.model.DietPlanMeal;
import com.gym.model.MealReplacementRecord;
import com.gym.model.PersonalizedDietPlan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PersonalizedDietDAO implements GenericDAO<PersonalizedDietPlan, Integer> {

    /**
     * Saves a generated PersonalizedDietPlan and its 5 meals cleanly inside a JDBC transaction.
     */
    public synchronized int savePersonalizedPlan(PersonalizedDietPlan plan) throws GymException {
        if (plan == null || plan.getUserId() <= 0) {
            throw new ValidationException("Valid logged-in member identity is required to save a diet plan.");
        }
        plan.recalculateTotals();

        String insertPlanSql = "INSERT INTO personalized_diet_plans "
                + "(user_id, gym_id, member_email, plan_title, fitness_goal, body_type, "
                + "target_calories, total_calories, total_protein, total_carbs, total_fats, total_cost, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        String insertMealSql = "INSERT INTO diet_plan_meals "
                + "(plan_id, meal_slot, food_id, food_name, serving_size, servings_multiplier, "
                + "calories, protein, carbs, fats, cost, match_score) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int generatedPlanId = 0;
            try (PreparedStatement ps = conn.prepareStatement(insertPlanSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, plan.getUserId());
                ps.setString(2, plan.getGymId() != null ? plan.getGymId() : "");
                ps.setString(3, plan.getMemberEmail() != null ? plan.getMemberEmail().trim().toLowerCase() : "");
                ps.setString(4, plan.getPlanTitle());
                ps.setString(5, plan.getFitnessGoal());
                ps.setString(6, plan.getBodyType());
                ps.setInt(7, plan.getTargetCalories());
                ps.setInt(8, plan.getTotalCalories());
                ps.setDouble(9, plan.getTotalProtein());
                ps.setDouble(10, plan.getTotalCarbs());
                ps.setDouble(11, plan.getTotalFats());
                ps.setDouble(12, plan.getTotalCost());
                ps.setString(13, plan.getStatus() != null ? plan.getStatus() : "ACTIVE");
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedPlanId = keys.getInt(1);
                    }
                }
            }

            if (generatedPlanId <= 0) {
                throw new SQLException("Failed to retrieve generated plan ID.");
            }
            plan.setId(generatedPlanId);

            try (PreparedStatement mealPs = conn.prepareStatement(insertMealSql, Statement.RETURN_GENERATED_KEYS)) {
                for (DietPlanMeal meal : plan.getOrderedMeals()) {
                    meal.setPlanId(generatedPlanId);
                    mealPs.setInt(1, generatedPlanId);
                    mealPs.setString(2, meal.getMealSlot());
                    mealPs.setInt(3, meal.getFoodId());
                    mealPs.setString(4, meal.getFoodName());
                    mealPs.setString(5, meal.getServingSize());
                    mealPs.setDouble(6, meal.getServingsMultiplier());
                    mealPs.setInt(7, meal.getCalories());
                    mealPs.setDouble(8, meal.getProtein());
                    mealPs.setDouble(9, meal.getCarbs());
                    mealPs.setDouble(10, meal.getFats());
                    mealPs.setDouble(11, meal.getCost());
                    mealPs.setInt(12, meal.getMatchScore());
                    mealPs.addBatch();
                }
                mealPs.executeBatch();
            }

            conn.commit();
            return generatedPlanId;
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new GymException("Database error saving personalized diet plan: " + ex.getMessage(), ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Persists a meal replacement inside a saved plan and records audit entry in meal_replacements.
     */
    public synchronized boolean persistMealReplacement(
            PersonalizedDietPlan plan,
            DietPlanMeal updatedMeal,
            MealReplacementRecord auditRecord) throws GymException {

        if (plan == null || plan.getId() <= 0) {
            return false; // unsaved preview plan updates in memory until member clicks Save Plan
        }

        plan.recalculateTotals();
        String updateMealSql = "UPDATE diet_plan_meals SET food_id = ?, food_name = ?, serving_size = ?, "
                + "servings_multiplier = ?, calories = ?, protein = ?, carbs = ?, fats = ?, cost = ?, match_score = ? "
                + "WHERE plan_id = ? AND meal_slot = ?";

        String updatePlanTotalsSql = "UPDATE personalized_diet_plans SET total_calories = ?, total_protein = ?, "
                + "total_carbs = ?, total_fats = ?, total_cost = ? WHERE id = ? AND user_id = ?";

        String insertAuditSql = "INSERT INTO meal_replacements "
                + "(plan_id, user_id, meal_slot, old_food_id, old_food_name, new_food_id, new_food_name) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(updateMealSql)) {
                ps.setInt(1, updatedMeal.getFoodId());
                ps.setString(2, updatedMeal.getFoodName());
                ps.setString(3, updatedMeal.getServingSize());
                ps.setDouble(4, updatedMeal.getServingsMultiplier());
                ps.setInt(5, updatedMeal.getCalories());
                ps.setDouble(6, updatedMeal.getProtein());
                ps.setDouble(7, updatedMeal.getCarbs());
                ps.setDouble(8, updatedMeal.getFats());
                ps.setDouble(9, updatedMeal.getCost());
                ps.setInt(10, updatedMeal.getMatchScore());
                ps.setInt(11, plan.getId());
                ps.setString(12, updatedMeal.getMealSlot());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updatePlanTotalsSql)) {
                ps.setInt(1, plan.getTotalCalories());
                ps.setDouble(2, plan.getTotalProtein());
                ps.setDouble(3, plan.getTotalCarbs());
                ps.setDouble(4, plan.getTotalFats());
                ps.setDouble(5, plan.getTotalCost());
                ps.setInt(6, plan.getId());
                ps.setInt(7, plan.getUserId());
                ps.executeUpdate();
            }

            if (auditRecord != null) {
                try (PreparedStatement ps = conn.prepareStatement(insertAuditSql)) {
                    ps.setInt(1, plan.getId());
                    ps.setInt(2, auditRecord.getUserId());
                    ps.setString(3, auditRecord.getMealSlot());
                    ps.setInt(4, auditRecord.getOldFoodId());
                    ps.setString(5, auditRecord.getOldFoodName());
                    ps.setInt(6, auditRecord.getNewFoodId());
                    ps.setString(7, auditRecord.getNewFoodName());
                    ps.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new GymException("Failed to persist meal replacement: " + ex.getMessage(), ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Fetches all saved diet plans strictly belonging to the logged-in member.
     */
    public List<PersonalizedDietPlan> getPlansForUser(int userId) throws GymException {
        List<PersonalizedDietPlan> plans = new ArrayList<>();
        if (userId <= 0) {
            return plans;
        }

        String sql = "SELECT * FROM personalized_diet_plans WHERE user_id = ? ORDER BY id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PersonalizedDietPlan plan = mapPlan(rs);
                    loadMealsIntoPlan(conn, plan);
                    plans.add(plan);
                }
            }
        } catch (SQLException ex) {
            throw new GymException("Database error loading member diet plans: " + ex.getMessage(), ex);
        }
        return plans;
    }

    public List<MealReplacementRecord> getReplacementHistoryForUser(int userId) throws GymException {
        List<MealReplacementRecord> history = new ArrayList<>();
        if (userId <= 0) {
            return history;
        }
        String sql = "SELECT * FROM meal_replacements WHERE user_id = ? ORDER BY id DESC LIMIT 30";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(new MealReplacementRecord(
                            rs.getInt("id"),
                            rs.getInt("plan_id"),
                            rs.getInt("user_id"),
                            rs.getString("meal_slot"),
                            rs.getInt("old_food_id"),
                            rs.getString("old_food_name"),
                            rs.getInt("new_food_id"),
                            rs.getString("new_food_name"),
                            rs.getTimestamp("replaced_at")
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new GymException("Error loading replacement history: " + ex.getMessage(), ex);
        }
        return history;
    }

    public synchronized boolean deletePlan(int planId, int userId) throws GymException {
        String sql = "DELETE FROM personalized_diet_plans WHERE id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, planId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new GymException("Failed to delete diet plan: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<PersonalizedDietPlan> getAll() throws SQLException {
        List<PersonalizedDietPlan> list = new ArrayList<>();
        String sql = "SELECT * FROM personalized_diet_plans ORDER BY id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                PersonalizedDietPlan p = mapPlan(rs);
                loadMealsIntoPlan(conn, p);
                list.add(p);
            }
        }
        return list;
    }

    @Override
    public PersonalizedDietPlan findById(Integer id) throws SQLException {
        if (id == null) {
            return null;
        }
        String sql = "SELECT * FROM personalized_diet_plans WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PersonalizedDietPlan p = mapPlan(rs);
                    loadMealsIntoPlan(conn, p);
                    return p;
                }
            }
        }
        return null;
    }

    private void loadMealsIntoPlan(Connection conn, PersonalizedDietPlan plan) throws SQLException {
        String sql = "SELECT m.*, fi.food_category, fi.dietary_classification, fi.cuisine "
                   + "FROM diet_plan_meals m "
                   + "LEFT JOIN food_items fi ON m.food_id = fi.id "
                   + "WHERE m.plan_id = ? ORDER BY m.id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, plan.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DietPlanMeal meal = new DietPlanMeal(
                            rs.getInt("id"),
                            rs.getInt("plan_id"),
                            rs.getString("meal_slot"),
                            rs.getInt("food_id"),
                            rs.getString("food_name"),
                            rs.getString("serving_size"),
                            rs.getDouble("servings_multiplier"),
                            rs.getInt("calories"),
                            rs.getDouble("protein"),
                            rs.getDouble("carbs"),
                            rs.getDouble("fats"),
                            rs.getDouble("cost"),
                            rs.getInt("match_score")
                    );
                    meal.setFoodCategory(rs.getString("food_category"));
                    meal.setDietaryClassification(rs.getString("dietary_classification"));
                    meal.setCuisine(rs.getString("cuisine"));
                    plan.putMeal(meal.getMealSlot(), meal);
                }
            }
        }
    }

    private PersonalizedDietPlan mapPlan(ResultSet rs) throws SQLException {
        PersonalizedDietPlan p = new PersonalizedDietPlan();
        p.setId(rs.getInt("id"));
        p.setUserId(rs.getInt("user_id"));
        p.setGymId(rs.getString("gym_id"));
        p.setMemberEmail(rs.getString("member_email"));
        p.setPlanTitle(rs.getString("plan_title"));
        p.setFitnessGoal(rs.getString("fitness_goal"));
        p.setBodyType(rs.getString("body_type"));
        p.setTargetCalories(rs.getInt("target_calories"));
        p.setTotalCalories(rs.getInt("total_calories"));
        p.setTotalProtein(rs.getDouble("total_protein"));
        p.setTotalCarbs(rs.getDouble("total_carbs"));
        p.setTotalFats(rs.getDouble("total_fats"));
        p.setTotalCost(rs.getDouble("total_cost"));
        p.setStatus(rs.getString("status"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        return p;
    }
}
