/**
 * Date: 2026-12-07
 * Syllabus: Lecture 17-20 (JDBC CRUD, PreparedStatement, ResultSet Mapping),
 *           Lecture 24 (GenericDAO<FoodItem, Integer>), Lecture 6-7 (HashMap)
 */
package com.gym.dao;

import com.gym.config.DBConnection;
import com.gym.model.FoodItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FoodItemDAO implements GenericDAO<FoodItem, Integer> {

    private final Map<Integer, FoodItem> foodCache = new HashMap<>();

    @Override
    public List<FoodItem> getAll() throws SQLException {
        List<FoodItem> list = new ArrayList<>();
        String sql = "SELECT * FROM food_items ORDER BY id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                FoodItem item = mapResultSet(rs);
                list.add(item);
                foodCache.put(item.getId(), item);
            }
        }
        return list;
    }

    /**
     * Safe retrieval that attempts DB load and falls back to default catalog if DB is unavailable.
     */
    public List<FoodItem> getAllSafe() {
        try {
            List<FoodItem> items = getAll();
            if (!items.isEmpty()) {
                return items;
            }
        } catch (SQLException ex) {
            System.err.println("Note loading food_items from DB: " + ex.getMessage());
        }
        List<FoodItem> defaults = FoodItem.getDefaultFoodSeed();
        for (int i = 0; i < defaults.size(); i++) {
            defaults.get(i).setId(i + 1);
        }
        return defaults;
    }

    @Override
    public FoodItem findById(Integer id) throws SQLException {
        if (id == null) {
            return null;
        }
        if (foodCache.containsKey(id)) {
            return foodCache.get(id);
        }
        String sql = "SELECT * FROM food_items WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    FoodItem item = mapResultSet(rs);
                    foodCache.put(item.getId(), item);
                    return item;
                }
            }
        }
        return null;
    }

    private FoodItem mapResultSet(ResultSet rs) throws SQLException {
        return new FoodItem(
                rs.getInt("id"),
                rs.getString("food_name"),
                rs.getString("food_category"),
                rs.getString("dietary_classification"),
                rs.getString("cuisine"),
                rs.getString("meal_slot"),
                rs.getString("serving_size"),
                rs.getInt("calories"),
                rs.getDouble("protein"),
                rs.getDouble("carbohydrates"),
                rs.getDouble("fats"),
                rs.getDouble("price_per_serving"),
                rs.getString("allergen_tags")
        );
    }
}
