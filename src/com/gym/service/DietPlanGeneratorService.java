/**
 * Date: 2026-12-07
 * Syllabus: Lecture 5-7 (Queue, Deque, TreeMap, HashSet),
 *           Lecture 21-23 (Streams & Lambdas), Lecture 3-4 (DietGenerationException)
 */
package com.gym.service;

import com.gym.exception.DietGenerationException;
import com.gym.exception.ValidationException;
import com.gym.model.DietPlanMeal;
import com.gym.model.FoodItem;
import com.gym.model.MemberDietPreference;
import com.gym.model.PersonalizedDietPlan;
import com.gym.model.ScoredFoodItem;
import com.gym.model.User;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class DietPlanGeneratorService {

    private final CalorieCalculatorService calorieService = new CalorieCalculatorService();
    private final DietRecommendationService recommendationService = new DietRecommendationService();

    /**
     * Computes slot-by-slot calorie allocations using TreeMap ordered by daily meal sequence.
     */
    public Map<Integer, Integer> calculateSlotCalorieDistribution(int totalTargetCalories, int preferredMeals) {
        Map<Integer, Integer> slotCalories = new TreeMap<>();
        // Weight split across the 5 standard daily slots: Breakfast, Snack1, Lunch, Snack2, Dinner
        if (preferredMeals <= 3) {
            slotCalories.put(0, (int) Math.round(totalTargetCalories * 0.28)); // Breakfast
            slotCalories.put(1, (int) Math.round(totalTargetCalories * 0.08)); // Mid-Morning Snack
            slotCalories.put(2, (int) Math.round(totalTargetCalories * 0.32)); // Lunch
            slotCalories.put(3, (int) Math.round(totalTargetCalories * 0.07)); // Evening Snack
            slotCalories.put(4, (int) Math.round(totalTargetCalories * 0.25)); // Dinner
        } else {
            slotCalories.put(0, (int) Math.round(totalTargetCalories * 0.24)); // Breakfast
            slotCalories.put(1, (int) Math.round(totalTargetCalories * 0.11)); // Mid-Morning Snack
            slotCalories.put(2, (int) Math.round(totalTargetCalories * 0.29)); // Lunch
            slotCalories.put(3, (int) Math.round(totalTargetCalories * 0.11)); // Evening Snack
            slotCalories.put(4, (int) Math.round(totalTargetCalories * 0.25)); // Dinner
        }
        return slotCalories;
    }

    /**
     * Generates a complete 5-meal PersonalizedDietPlan respecting strict dietary restrictions,
     * allergies, disliked foods, budget constraints, and calorie goals.
     */
    public PersonalizedDietPlan generatePlan(User member, MemberDietPreference pref, List<FoodItem> allFoods)
            throws ValidationException, DietGenerationException {

        calorieService.validatePreferences(pref);
        if (allFoods == null || allFoods.isEmpty()) {
            throw new DietGenerationException("The food database is empty. Cannot generate a diet plan.");
        }

        int targetCalories = pref.getTargetCalories() > 0
                ? pref.getTargetCalories()
                : calorieService.calculateRecommendedTargetCalories(
                        calorieService.calculateMaintenanceCalories(
                                calorieService.calculateBmr(pref.getAge(), pref.getSex(), pref.getHeightCm(), pref.getWeightKg()),
                                pref.getActivityLevel()),
                        pref.getFitnessGoal());

        Map<Integer, Integer> slotCalories = calculateSlotCalorieDistribution(targetCalories, pref.getMealsPerDay());
        double[] budgetWeights = {0.22, 0.13, 0.28, 0.12, 0.25};

        // Queue / Deque of pending meal slots (Lecture 6-7)
        Deque<String> pendingSlots = new ArrayDeque<>();
        for (String slot : PersonalizedDietPlan.STANDARD_SLOTS) {
            pendingSlots.offer(slot);
        }

        PersonalizedDietPlan plan = new PersonalizedDietPlan();
        if (member != null) {
            plan.setUserId(member.getId());
            plan.setGymId(member.getGymId());
            plan.setMemberEmail(member.getEmail());
        }
        plan.setPlanTitle(pref.getDietaryPreference() + " " + pref.getFitnessGoal() + " Plan");
        plan.setFitnessGoal(pref.getFitnessGoal());
        plan.setBodyType(pref.getBodyType());
        plan.setTargetCalories(targetCalories);

        // Track already-picked food IDs in HashSet to encourage variety across snacks/main meals
        Set<Integer> usedFoodIds = new HashSet<>();
        double runningCost = 0.0;

        int index = 0;
        while (!pendingSlots.isEmpty()) {
            String slot = pendingSlots.poll();
            int slotCalTarget = slotCalories.get(index);
            double slotBudgetShare = pref.getDailyBudget() * budgetWeights[index];

            DietRecommendationService.RankedRecommendationSet<ScoredFoodItem> ranked =
                    recommendationService.rankFoodsForSlot(
                            allFoods, pref, slot, slotCalTarget, slotBudgetShare,
                            ScoredFoodItem.BY_MATCH_SCORE_DESC, 0, 15);

            List<ScoredFoodItem> candidates = ranked.getItems();
            if (candidates.isEmpty()) {
                throw new DietGenerationException(
                        "No suitable food items found for '" + slot + "' under your strict "
                        + pref.getDietaryPreference() + " preference, allergies (" + safeText(pref.getAllergies())
                        + "), and dislikes (" + safeText(pref.getDislikedFoods()) + "). "
                        + "Please adjust your allergies/dislikes or dietary options and try again.");
            }

            // Pick highest-scoring affordable food item not yet used today (if available)
            ScoredFoodItem chosen = pickBestAffordableCandidate(candidates, usedFoodIds, runningCost, pref.getDailyBudget(), index);
            if (chosen == null) {
                throw new DietGenerationException(
                        "Unable to build a complete 5-meal plan within your daily budget of Rs. "
                        + String.format("%.0f", pref.getDailyBudget())
                        + ". Consider increasing your daily food budget slightly or widening food options.");
            }

            usedFoodIds.add(chosen.getFood().getId());
            runningCost += chosen.getScaledCost();

            DietPlanMeal meal = new DietPlanMeal(
                    0,
                    0,
                    slot,
                    chosen.getFood().getId(),
                    chosen.getFood().getFoodName(),
                    chosen.getFormattedServing(),
                    chosen.getServingMultiplier(),
                    chosen.getScaledCalories(),
                    chosen.getScaledProtein(),
                    chosen.getScaledCarbs(),
                    chosen.getScaledFats(),
                    chosen.getScaledCost(),
                    chosen.getMatchScore()
            );
            plan.putMeal(slot, meal);
            index++;
        }

        return plan;
    }

    private ScoredFoodItem pickBestAffordableCandidate(
            List<ScoredFoodItem> candidates,
            Set<Integer> usedFoodIds,
            double runningCost,
            double dailyBudget,
            int slotIndex) {

        double remainingMinReserve = (4 - slotIndex) * 25.0; // reserve at least Rs. 25 per remaining slot

        // First pass: prefer unique foods within remaining budget
        for (ScoredFoodItem s : candidates) {
            if (!usedFoodIds.contains(s.getFood().getId())
                    && (runningCost + s.getScaledCost() + remainingMinReserve) <= dailyBudget * 1.05) {
                return s;
            }
        }
        // Second pass: allow repeated food if unique ones exceed budget, still respecting budget
        for (ScoredFoodItem s : candidates) {
            if ((runningCost + s.getScaledCost() + remainingMinReserve) <= dailyBudget * 1.05) {
                return s;
            }
        }
        // Third pass: pick the cheapest valid option if total still fits dailyBudget
        ScoredFoodItem cheapest = candidates.stream()
                .min(ScoredFoodItem.BY_PRICE_ASC)
                .orElse(null);

        if (cheapest != null && (runningCost + cheapest.getScaledCost()) <= dailyBudget * 1.08) {
            return cheapest;
        }
        return null;
    }

    private String safeText(String val) {
        return (val == null || val.trim().isEmpty()) ? "None" : val.trim();
    }
}
