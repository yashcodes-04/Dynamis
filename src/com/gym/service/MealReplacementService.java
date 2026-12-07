/**
 * Date: 2026-12-07
 * Syllabus: Lecture 5-8 (LinkedList, Deque, Comparator), Lecture 21-23 (Streams & Method References)
 */
package com.gym.service;

import com.gym.exception.DietGenerationException;
import com.gym.model.DietPlanMeal;
import com.gym.model.FoodItem;
import com.gym.model.MealReplacementRecord;
import com.gym.model.MemberDietPreference;
import com.gym.model.PersonalizedDietPlan;
import com.gym.model.ScoredFoodItem;

import java.sql.Timestamp;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

public class MealReplacementService {

    private final DietRecommendationService recommendationService = new DietRecommendationService();

    // LinkedList storing in-session replacement history (Lecture 5)
    private final LinkedList<MealReplacementRecord> sessionReplacementHistory = new LinkedList<>();

    /**
     * Finds, ranks, and compares replacement options for a meal slot while preserving member preferences.
     */
    public List<ScoredFoodItem> findReplacementOptions(
            PersonalizedDietPlan currentPlan,
            String mealSlot,
            MemberDietPreference pref,
            List<FoodItem> allFoods,
            Comparator<ScoredFoodItem> sortComparator) throws DietGenerationException {

        if (currentPlan == null || pref == null) {
            throw new DietGenerationException("Generate a diet plan first before replacing meals.");
        }

        DietPlanMeal currentMeal = currentPlan.getMeal(mealSlot);
        int currentFoodId = currentMeal != null ? currentMeal.getFoodId() : -1;
        int slotCalTarget = currentMeal != null ? currentMeal.getCalories() : Math.max(150, pref.getTargetCalories() / 5);
        double slotBudgetShare = pref.getDailyBudget() / 5.0;

        DietRecommendationService.RankedRecommendationSet<ScoredFoodItem> ranked =
                recommendationService.rankFoodsForSlot(
                        allFoods, pref, mealSlot, slotCalTarget, slotBudgetShare,
                        sortComparator, 0, 30);

        List<ScoredFoodItem> alternatives = ranked.getItems().stream()
                .filter(s -> s.getFood().getId() != currentFoodId)
                .collect(Collectors.toList());

        if (alternatives.isEmpty()) {
            throw new DietGenerationException("No alternative eligible foods found for '" + mealSlot + "' matching your restrictions.");
        }
        return alternatives;
    }

    /**
     * Builds a formatted comparison string comparing candidate replacement against current meal (Lecture 2 StringBuilder).
     */
    public String buildNutritionalComparison(DietPlanMeal currentMeal, ScoredFoodItem candidate) {
        if (currentMeal == null || candidate == null) {
            return "";
        }
        int calDiff = candidate.getScaledCalories() - currentMeal.getCalories();
        double proDiff = Math.round((candidate.getScaledProtein() - currentMeal.getProtein()) * 10.0) / 10.0;
        double costDiff = Math.round((candidate.getScaledCost() - currentMeal.getCost()) * 10.0) / 10.0;

        StringBuilder sb = new StringBuilder();
        sb.append(calDiff >= 0 ? "+" : "").append(calDiff).append(" kcal  |  ");
        sb.append(proDiff >= 0 ? "+" : "").append(String.format("%.1f", proDiff)).append("g P  |  ");
        sb.append(costDiff >= 0 ? "+Rs." : "-Rs.").append(String.format("%.0f", Math.abs(costDiff)));
        return sb.toString();
    }

    /**
     * Replaces the meal in the plan, recalculates nutritional totals, and returns an audit record.
     */
    public MealReplacementRecord applyMealReplacement(
            PersonalizedDietPlan plan,
            String mealSlot,
            ScoredFoodItem selectedAlternative,
            int userId) {

        DietPlanMeal oldMeal = plan.getMeal(mealSlot);
        int oldFoodId = oldMeal != null ? oldMeal.getFoodId() : 0;
        String oldFoodName = oldMeal != null ? oldMeal.getFoodName() : "None";

        DietPlanMeal updatedMeal = new DietPlanMeal(
                oldMeal != null ? oldMeal.getId() : 0,
                plan.getId(),
                mealSlot,
                selectedAlternative.getFood().getId(),
                selectedAlternative.getFood().getFoodName(),
                selectedAlternative.getFormattedServing(),
                selectedAlternative.getServingMultiplier(),
                selectedAlternative.getScaledCalories(),
                selectedAlternative.getScaledProtein(),
                selectedAlternative.getScaledCarbs(),
                selectedAlternative.getScaledFats(),
                selectedAlternative.getScaledCost(),
                selectedAlternative.getMatchScore()
        );
        updatedMeal.setFoodCategory(selectedAlternative.getFood().getFoodCategory());
        updatedMeal.setDietaryClassification(selectedAlternative.getFood().getDietaryClassification());
        updatedMeal.setCuisine(selectedAlternative.getFood().getCuisine());

        plan.putMeal(mealSlot, updatedMeal); // automatically recalculates daily totals

        MealReplacementRecord record = new MealReplacementRecord(
                0,
                plan.getId(),
                userId,
                mealSlot,
                oldFoodId,
                oldFoodName,
                updatedMeal.getFoodId(),
                updatedMeal.getFoodName(),
                new Timestamp(System.currentTimeMillis())
        );
        sessionReplacementHistory.addFirst(record);
        return record;
    }

    public List<MealReplacementRecord> getSessionReplacementHistory() {
        return sessionReplacementHistory;
    }
}
