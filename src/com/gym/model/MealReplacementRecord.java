/**
 * Date: 2026-12-07
 */
package com.gym.model;

import java.sql.Timestamp;

public class MealReplacementRecord {

    private int id;
    private int planId;
    private int userId;
    private String mealSlot;
    private int oldFoodId;
    private String oldFoodName;
    private int newFoodId;
    private String newFoodName;
    private Timestamp replacedAt;

    public MealReplacementRecord() {}

    public MealReplacementRecord(int id, int planId, int userId, String mealSlot,
                                 int oldFoodId, String oldFoodName,
                                 int newFoodId, String newFoodName, Timestamp replacedAt) {
        this.id = id;
        this.planId = planId;
        this.userId = userId;
        this.mealSlot = mealSlot;
        this.oldFoodId = oldFoodId;
        this.oldFoodName = oldFoodName;
        this.newFoodId = newFoodId;
        this.newFoodName = newFoodName;
        this.replacedAt = replacedAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPlanId() { return planId; }
    public void setPlanId(int planId) { this.planId = planId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getMealSlot() { return mealSlot; }
    public void setMealSlot(String mealSlot) { this.mealSlot = mealSlot; }

    public int getOldFoodId() { return oldFoodId; }
    public void setOldFoodId(int oldFoodId) { this.oldFoodId = oldFoodId; }

    public String getOldFoodName() { return oldFoodName; }
    public void setOldFoodName(String oldFoodName) { this.oldFoodName = oldFoodName; }

    public int getNewFoodId() { return newFoodId; }
    public void setNewFoodId(int newFoodId) { this.newFoodId = newFoodId; }

    public String getNewFoodName() { return newFoodName; }
    public void setNewFoodName(String newFoodName) { this.newFoodName = newFoodName; }

    public Timestamp getReplacedAt() { return replacedAt; }
    public void setReplacedAt(Timestamp replacedAt) { this.replacedAt = replacedAt; }
}
