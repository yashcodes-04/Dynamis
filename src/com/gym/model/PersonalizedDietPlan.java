/**
 * Date: 2026-12-07
 * Syllabus: Lecture 2 (2D Arrays), Lecture 6-7 (LinkedHashMap & Iterator), Lecture 8 (Comparable)
 */
package com.gym.model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PersonalizedDietPlan implements Comparable<PersonalizedDietPlan> {

    public static final String[] STANDARD_SLOTS = {
            "Breakfast",
            "Mid-Morning Snack",
            "Lunch",
            "Evening Snack",
            "Dinner"
    };

    private int id;
    private int userId;
    private String gymId;
    private String memberEmail;
    private String planTitle;
    private String fitnessGoal;
    private String bodyType;
    private int targetCalories;
    private int totalCalories;
    private double totalProtein;
    private double totalCarbs;
    private double totalFats;
    private double totalCost;
    private String status;
    private Timestamp createdAt;

    private final Map<String, DietPlanMeal> mealsBySlot = new LinkedHashMap<>();

    public PersonalizedDietPlan() {
        this.status = "ACTIVE";
    }

    public void putMeal(String slot, DietPlanMeal meal) {
        if (slot != null && meal != null) {
            mealsBySlot.put(slot, meal);
            recalculateTotals();
        }
    }

    public DietPlanMeal getMeal(String slot) {
        return mealsBySlot.get(slot);
    }

    public List<DietPlanMeal> getOrderedMeals() {
        List<DietPlanMeal> list = new ArrayList<>();
        for (String slot : STANDARD_SLOTS) {
            if (mealsBySlot.containsKey(slot)) {
                list.add(mealsBySlot.get(slot));
            }
        }
        Iterator<Map.Entry<String, DietPlanMeal>> it = mealsBySlot.entrySet().iterator();
        while (it.hasNext()) {
            DietPlanMeal meal = it.next().getValue();
            if (!list.contains(meal)) {
                list.add(meal);
            }
        }
        return list;
    }

    public void recalculateTotals() {
        int cal = 0;
        double pro = 0.0;
        double carb = 0.0;
        double fat = 0.0;
        double cost = 0.0;

        Iterator<DietPlanMeal> it = mealsBySlot.values().iterator();
        while (it.hasNext()) {
            DietPlanMeal m = it.next();
            cal += m.getCalories();
            pro += m.getProtein();
            carb += m.getCarbohydrates();
            fat += m.getFats();
            cost += m.getCost();
        }

        this.totalCalories = cal;
        this.totalProtein = Math.round(pro * 10.0) / 10.0;
        this.totalCarbs = Math.round(carb * 10.0) / 10.0;
        this.totalFats = Math.round(fat * 10.0) / 10.0;
        this.totalCost = Math.round(cost * 100.0) / 100.0;
    }

    /**
     * Lecture 2: Multi-dimensional array representation [mealRow][col] for table & export summary.
     */
    public String[][] toMealScheduleMatrix() {
        List<DietPlanMeal> ordered = getOrderedMeals();
        String[][] matrix = new String[ordered.size()][7];
        for (int i = 0; i < ordered.size(); i++) {
            DietPlanMeal m = ordered.get(i);
            matrix[i][0] = m.getMealSlot();
            matrix[i][1] = m.getFoodName();
            matrix[i][2] = m.getServingSize();
            matrix[i][3] = m.getCalories() + " kcal";
            matrix[i][4] = String.format("%.1fg", m.getProtein());
            matrix[i][5] = String.format("%.1fg", m.getCarbohydrates());
            matrix[i][6] = "Rs. " + String.format("%.0f", m.getCost());
        }
        return matrix;
    }

    @Override
    public int compareTo(PersonalizedDietPlan other) {
        if (other == null) return -1;
        return Integer.compare(other.id, this.id);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getGymId() { return gymId; }
    public void setGymId(String gymId) { this.gymId = gymId; }

    public String getMemberEmail() { return memberEmail; }
    public void setMemberEmail(String memberEmail) { this.memberEmail = memberEmail; }

    public String getPlanTitle() { return planTitle; }
    public void setPlanTitle(String planTitle) { this.planTitle = planTitle; }

    public String getFitnessGoal() { return fitnessGoal; }
    public void setFitnessGoal(String fitnessGoal) { this.fitnessGoal = fitnessGoal; }

    public String getBodyType() { return bodyType; }
    public void setBodyType(String bodyType) { this.bodyType = bodyType; }

    public int getTargetCalories() { return targetCalories; }
    public void setTargetCalories(int targetCalories) { this.targetCalories = targetCalories; }

    public int getTotalCalories() { return totalCalories; }
    public void setTotalCalories(int totalCalories) { this.totalCalories = totalCalories; }

    public double getTotalProtein() { return totalProtein; }
    public void setTotalProtein(double totalProtein) { this.totalProtein = totalProtein; }

    public double getTotalCarbs() { return totalCarbs; }
    public void setTotalCarbs(double totalCarbs) { this.totalCarbs = totalCarbs; }

    public double getTotalFats() { return totalFats; }
    public void setTotalFats(double totalFats) { this.totalFats = totalFats; }

    public double getTotalCost() { return totalCost; }
    public void setTotalCost(double totalCost) { this.totalCost = totalCost; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Map<String, DietPlanMeal> getMealsBySlot() { return mealsBySlot; }
}
