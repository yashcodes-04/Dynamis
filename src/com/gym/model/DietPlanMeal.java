/**
 * Date: 2026-12-07
 * Syllabus: Lecture 1 - Inheritance & Polymorphism
 */
package com.gym.model;

public class DietPlanMeal extends NutritionEntity implements NutritionEntity.NutritionComputable {

    private int planId;
    private String mealSlot; // Breakfast, Mid-Morning Snack, Lunch, Evening Snack, Dinner
    private int foodId;
    private String foodName;
    private String foodCategory;
    private String dietaryClassification;
    private String cuisine;
    private String servingSize;
    private double servingsMultiplier;
    private int calories;
    private double protein;
    private double carbs;
    private double fats;
    private double cost;
    private int matchScore;

    public DietPlanMeal() {
        this.servingsMultiplier = 1.0;
    }

    public DietPlanMeal(int id, int planId, String mealSlot, int foodId, String foodName,
                        String servingSize, double servingsMultiplier, int calories,
                        double protein, double carbs, double fats, double cost, int matchScore) {
        super(id);
        this.planId = planId;
        this.mealSlot = mealSlot;
        this.foodId = foodId;
        this.foodName = foodName;
        this.servingSize = servingSize;
        this.servingsMultiplier = servingsMultiplier;
        this.calories = calories;
        this.protein = protein;
        this.carbs = carbs;
        this.fats = fats;
        this.cost = cost;
        this.matchScore = matchScore;
    }

    @Override
    public String getSummaryLine() {
        return mealSlot + ": " + foodName + " (" + servingSize + ") -> " + calories + " kcal, "
                + String.format("%.1f", protein) + "g P, Rs." + String.format("%.0f", cost);
    }

    public int getPlanId() { return planId; }
    public void setPlanId(int planId) { this.planId = planId; }

    public String getMealSlot() { return mealSlot; }
    public void setMealSlot(String mealSlot) { this.mealSlot = mealSlot; }

    public int getFoodId() { return foodId; }
    public void setFoodId(int foodId) { this.foodId = foodId; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getFoodCategory() { return foodCategory; }
    public void setFoodCategory(String foodCategory) { this.foodCategory = foodCategory; }

    public String getDietaryClassification() { return dietaryClassification; }
    public void setDietaryClassification(String dietaryClassification) { this.dietaryClassification = dietaryClassification; }

    public String getCuisine() { return cuisine; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }

    public String getServingSize() { return servingSize; }
    public void setServingSize(String servingSize) { this.servingSize = servingSize; }

    public double getServingsMultiplier() { return servingsMultiplier; }
    public void setServingsMultiplier(double servingsMultiplier) { this.servingsMultiplier = servingsMultiplier; }

    @Override
    public int getCalories() { return calories; }
    public void setCalories(int calories) { this.calories = calories; }

    @Override
    public double getProtein() { return protein; }
    public void setProtein(double protein) { this.protein = protein; }

    @Override
    public double getCarbohydrates() { return carbs; }
    public void setCarbs(double carbs) { this.carbs = carbs; }

    public double getCarbs() { return carbs; }

    @Override
    public double getFats() { return fats; }
    public void setFats(double fats) { this.fats = fats; }

    public double getCost() { return cost; }
    public void setCost(double cost) { this.cost = cost; }

    @Override
    public double getEstimatedCost() { return cost; }

    public int getMatchScore() { return matchScore; }
    public void setMatchScore(int matchScore) { this.matchScore = matchScore; }
}
