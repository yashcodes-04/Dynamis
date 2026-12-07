/**
 * Date: 2026-12-07
 * Syllabus: Lecture 1 (Encapsulation), Lecture 5 (HashSet for restrictions parsing)
 */
package com.gym.model;

import java.sql.Timestamp;
import java.util.HashSet;
import java.util.Set;

public class MemberDietPreference {

    private int id;
    private int userId;
    private String gymId;
    private String memberEmail;

    // A. Physical Profile
    private int age;
    private String sex;           // Male, Female
    private double heightCm;
    private double weightKg;
    private String bodyType;      // Ectomorph, Mesomorph, Endomorph, Not sure

    // B. Fitness Goal
    private String fitnessGoal;   // Calorie Deficit - Fat Loss, Calorie Surplus - Weight Gain, Muscle Gain, Weight Maintenance, Body Recomposition

    // C. Activity Level
    private String activityLevel; // Sedentary, Lightly Active, Moderately Active, Very Active

    // D. Food Preferences
    private String dietaryPreference; // Vegetarian, Non-Vegetarian, Eggetarian, Vegan

    // E. Additional Preferences
    private String preferredCuisine;  // Indian, North Indian, South Indian, Continental, Mediterranean, Asian, Any
    private String preferredCategory; // All Categories, Chicken & Fish, Eggs, Paneer & Dairy, Dal & Legumes, Oats & Grains, Rice & Roti, Vegetables & Fruits
    private String dislikedFoods;
    private String allergies;
    private int mealsPerDay;
    private double dailyBudget;
    private String macroPreference;   // High-Protein, Balanced

    // Calorie Targets
    private double bmr;
    private int maintenanceCalories;
    private int targetCalories;
    private Timestamp updatedAt;

    public MemberDietPreference() {
        this.mealsPerDay = 5;
        this.bodyType = "Not sure";
        this.fitnessGoal = "Weight Maintenance";
        this.activityLevel = "Moderately Active";
        this.dietaryPreference = "Vegetarian";
        this.preferredCuisine = "Any";
        this.preferredCategory = "All Categories";
        this.macroPreference = "High-Protein";
        this.dailyBudget = 350.0;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getGymId() { return gymId; }
    public void setGymId(String gymId) { this.gymId = gymId; }

    public String getMemberEmail() { return memberEmail; }
    public void setMemberEmail(String memberEmail) { this.memberEmail = memberEmail; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }

    public double getHeightCm() { return heightCm; }
    public void setHeightCm(double heightCm) { this.heightCm = heightCm; }

    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }

    public String getBodyType() { return bodyType; }
    public void setBodyType(String bodyType) { this.bodyType = bodyType; }

    public String getFitnessGoal() { return fitnessGoal; }
    public void setFitnessGoal(String fitnessGoal) { this.fitnessGoal = fitnessGoal; }

    public String getActivityLevel() { return activityLevel; }
    public void setActivityLevel(String activityLevel) { this.activityLevel = activityLevel; }

    public String getDietaryPreference() { return dietaryPreference; }
    public void setDietaryPreference(String dietaryPreference) { this.dietaryPreference = dietaryPreference; }

    public String getPreferredCuisine() { return preferredCuisine; }
    public void setPreferredCuisine(String preferredCuisine) { this.preferredCuisine = preferredCuisine; }

    public String getPreferredCategory() { return preferredCategory; }
    public void setPreferredCategory(String preferredCategory) { this.preferredCategory = preferredCategory; }

    public String getDislikedFoods() { return dislikedFoods; }
    public void setDislikedFoods(String dislikedFoods) { this.dislikedFoods = dislikedFoods; }

    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }

    public int getMealsPerDay() { return mealsPerDay; }
    public void setMealsPerDay(int mealsPerDay) { this.mealsPerDay = mealsPerDay; }

    public double getDailyBudget() { return dailyBudget; }
    public void setDailyBudget(double dailyBudget) { this.dailyBudget = dailyBudget; }

    public String getMacroPreference() { return macroPreference; }
    public void setMacroPreference(String macroPreference) { this.macroPreference = macroPreference; }

    public double getBmr() { return bmr; }
    public void setBmr(double bmr) { this.bmr = bmr; }

    public int getMaintenanceCalories() { return maintenanceCalories; }
    public void setMaintenanceCalories(int maintenanceCalories) { this.maintenanceCalories = maintenanceCalories; }

    public int getTargetCalories() { return targetCalories; }
    public void setTargetCalories(int targetCalories) { this.targetCalories = targetCalories; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public Set<String> getAllergySet() {
        return parseTokenSet(allergies);
    }

    public Set<String> getDislikedSet() {
        return parseTokenSet(dislikedFoods);
    }

    private Set<String> parseTokenSet(String raw) {
        Set<String> set = new HashSet<>();
        if (raw == null || raw.trim().isEmpty() || "none".equalsIgnoreCase(raw.trim())) {
            return set;
        }
        String[] parts = raw.split(",");
        for (String part : parts) {
            String cleaned = part.trim().toLowerCase();
            if (!cleaned.isEmpty() && !"none".equals(cleaned)) {
                set.add(cleaned);
            }
        }
        return set;
    }
}
