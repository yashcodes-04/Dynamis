/**
 * Date: 2026-12-07
 * Syllabus: Lecture 17-20 (JDBC PreparedStatement CRUD & ResultSet Mapping),
 *           Lecture 24 (GenericDAO<MemberDietPreference, Integer>)
 */
package com.gym.dao;

import com.gym.config.DBConnection;
import com.gym.exception.GymException;
import com.gym.exception.ValidationException;
import com.gym.model.MemberDietPreference;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MemberPreferenceDAO implements GenericDAO<MemberDietPreference, Integer> {

    public synchronized boolean saveOrUpdatePreference(MemberDietPreference pref) throws GymException {
        if (pref == null || pref.getUserId() <= 0) {
            throw new ValidationException("Valid logged-in member user ID is required to save diet preferences.");
        }

        String sql = "INSERT INTO member_diet_preferences "
                + "(user_id, gym_id, member_email, age, sex, height_cm, weight_kg, body_type, "
                + "fitness_goal, activity_level, dietary_preference, preferred_cuisine, preferred_category, "
                + "disliked_foods, allergies, meals_per_day, daily_budget, macro_preference, "
                + "bmr, maintenance_calories, target_calories) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "gym_id = VALUES(gym_id), member_email = VALUES(member_email), "
                + "age = VALUES(age), sex = VALUES(sex), height_cm = VALUES(height_cm), weight_kg = VALUES(weight_kg), "
                + "body_type = VALUES(body_type), fitness_goal = VALUES(fitness_goal), activity_level = VALUES(activity_level), "
                + "dietary_preference = VALUES(dietary_preference), preferred_cuisine = VALUES(preferred_cuisine), "
                + "preferred_category = VALUES(preferred_category), "
                + "disliked_foods = VALUES(disliked_foods), allergies = VALUES(allergies), meals_per_day = VALUES(meals_per_day), "
                + "daily_budget = VALUES(daily_budget), macro_preference = VALUES(macro_preference), "
                + "bmr = VALUES(bmr), maintenance_calories = VALUES(maintenance_calories), target_calories = VALUES(target_calories)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pref.getUserId());
            ps.setString(2, pref.getGymId() != null ? pref.getGymId() : "");
            ps.setString(3, pref.getMemberEmail() != null ? pref.getMemberEmail().trim().toLowerCase() : "");
            ps.setInt(4, pref.getAge());
            ps.setString(5, pref.getSex());
            ps.setDouble(6, pref.getHeightCm());
            ps.setDouble(7, pref.getWeightKg());
            ps.setString(8, pref.getBodyType());
            ps.setString(9, pref.getFitnessGoal());
            ps.setString(10, pref.getActivityLevel());
            ps.setString(11, pref.getDietaryPreference());
            ps.setString(12, pref.getPreferredCuisine());
            ps.setString(13, pref.getPreferredCategory() != null ? pref.getPreferredCategory() : "All Categories");
            ps.setString(14, pref.getDislikedFoods() != null ? pref.getDislikedFoods().trim() : "");
            ps.setString(15, pref.getAllergies() != null ? pref.getAllergies().trim() : "");
            ps.setInt(16, pref.getMealsPerDay());
            ps.setDouble(17, pref.getDailyBudget());
            ps.setString(18, pref.getMacroPreference());
            ps.setDouble(19, pref.getBmr());
            ps.setInt(20, pref.getMaintenanceCalories());
            ps.setInt(21, pref.getTargetCalories());

            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new GymException("Database error saving diet preferences: " + ex.getMessage(), ex);
        }
    }

    public MemberDietPreference findByUserId(int userId) throws GymException {
        if (userId <= 0) {
            return null;
        }
        String sql = "SELECT * FROM member_diet_preferences WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSet(rs);
                }
            }
        } catch (SQLException ex) {
            throw new GymException("Database error loading diet preferences: " + ex.getMessage(), ex);
        }
        return null;
    }

    @Override
    public List<MemberDietPreference> getAll() throws SQLException {
        List<MemberDietPreference> list = new ArrayList<>();
        String sql = "SELECT * FROM member_diet_preferences ORDER BY id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSet(rs));
            }
        }
        return list;
    }

    @Override
    public MemberDietPreference findById(Integer id) throws SQLException {
        if (id == null) {
            return null;
        }
        String sql = "SELECT * FROM member_diet_preferences WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSet(rs);
                }
            }
        }
        return null;
    }

    private MemberDietPreference mapResultSet(ResultSet rs) throws SQLException {
        MemberDietPreference p = new MemberDietPreference();
        p.setId(rs.getInt("id"));
        p.setUserId(rs.getInt("user_id"));
        p.setGymId(rs.getString("gym_id"));
        p.setMemberEmail(rs.getString("member_email"));
        p.setAge(rs.getInt("age"));
        p.setSex(rs.getString("sex"));
        p.setHeightCm(rs.getDouble("height_cm"));
        p.setWeightKg(rs.getDouble("weight_kg"));
        p.setBodyType(rs.getString("body_type"));
        p.setFitnessGoal(rs.getString("fitness_goal"));
        p.setActivityLevel(rs.getString("activity_level"));
        p.setDietaryPreference(rs.getString("dietary_preference"));
        p.setPreferredCuisine(rs.getString("preferred_cuisine"));
        try {
            String cat = rs.getString("preferred_category");
            p.setPreferredCategory(cat != null && !cat.trim().isEmpty() ? cat : "All Categories");
        } catch (SQLException ignored) {
            p.setPreferredCategory("All Categories");
        }
        p.setDislikedFoods(rs.getString("disliked_foods"));
        p.setAllergies(rs.getString("allergies"));
        p.setMealsPerDay(rs.getInt("meals_per_day"));
        p.setDailyBudget(rs.getDouble("daily_budget"));
        p.setMacroPreference(rs.getString("macro_preference"));
        p.setBmr(rs.getDouble("bmr"));
        p.setMaintenanceCalories(rs.getInt("maintenance_calories"));
        p.setTargetCalories(rs.getInt("target_calories"));
        p.setUpdatedAt(rs.getTimestamp("updated_at"));
        return p;
    }
}
